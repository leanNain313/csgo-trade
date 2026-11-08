package com.csgo.trading.service.payment;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.Mode;
import cn.hutool.crypto.Padding;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.crypto.symmetric.AES;
import com.csgo.trading.config.properties.PayProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.regex.Pattern;

/**
 * 支付密钥的对称加解密。
 * <p>
 * 管理员在后台录入的应用私钥与支付宝公钥会先用 AES-256-CBC 加密再落库，主密钥不随密钥一起进数据库。
 * 主密钥来源按顺序取：环境变量 {@code PAY_SECRET_KEY}，其次自动生成并复用的主密钥文件。
 * 这样部署时可以显式注入主密钥，本地调试也无需额外配置即可保存密钥。
 * 采用随机 IV 并把 IV 拼接在密文前，同一明文每次加密结果不同，避免密文可比较。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaySecretCipher {

    private static final int IV_LENGTH = 16;
    private static final int MASTER_KEY_BYTES = 32;
    /** Base64 密钥的最小长度，短于此值一定不是 RSA 密钥 */
    private static final int MIN_PLAIN_KEY_LENGTH = 100;
    private static final Pattern BASE64_PATTERN = Pattern.compile("^[A-Za-z0-9+/=]+$");
    private static final SecureRandom RANDOM = new SecureRandom();
    /** 主密钥来源：环境变量 */
    public static final String SOURCE_ENVIRONMENT = "ENVIRONMENT";
    /** 主密钥来源：本地主密钥文件 */
    public static final String SOURCE_FILE = "FILE";
    /** 主密钥来源：不可用 */
    public static final String SOURCE_NONE = "NONE";

    private final PayProperties payProperties;

    /** 解析后的主密钥，首次使用时初始化 */
    private volatile String masterSecret;
    /** 主密钥来源 */
    private volatile String masterSecretSource = SOURCE_NONE;

    /**
     * 是否可以加密落库。
     * @return 主密钥可用时返回 true
     */
    public boolean enabled() {
        return StrUtil.isNotBlank(resolveMasterSecret());
    }

    /**
     * 当前主密钥来源，便于后台展示。
     * @return ENVIRONMENT / FILE / NONE
     */
    public String secretSource() {
        resolveMasterSecret();
        return masterSecretSource;
    }

    /**
     * 加密明文密钥。
     * @param plain 明文密钥
     * @return Base64(IV + 密文)
     * @throws IllegalStateException 主密钥不可用时
     */
    public String encrypt(String plain) {
        String secret = resolveMasterSecret();
        if (StrUtil.isBlank(secret)) {
            throw new IllegalStateException("主密钥不可用，无法保存密钥");
        }
        try {
            byte[] iv = new byte[IV_LENGTH];
            RANDOM.nextBytes(iv);
            AES aes = new AES(Mode.CBC, Padding.PKCS5Padding, DigestUtil.sha256(StrUtil.utf8Bytes(secret)), iv);
            byte[] cipher = aes.encrypt(StrUtil.utf8Bytes(plain));
            byte[] payload = new byte[IV_LENGTH + cipher.length];
            System.arraycopy(iv, 0, payload, 0, IV_LENGTH);
            System.arraycopy(cipher, 0, payload, IV_LENGTH, cipher.length);
            return Base64.getEncoder().encodeToString(payload);
        } catch (RuntimeException e) {
            throw new IllegalStateException("支付密钥加密失败，请检查主密钥配置");
        }
    }

    /**
     * 解密数据库中保存的密钥。
     * <p>
     * 解密结果必须是像样的 RSA 密钥才认，否则返回空串：密文列被直接写入明文或换了主密钥时，
     * AES 解出来的只会是乱码，偶尔还能碰巧通过填充校验，若不校验会被当成"已配置"，
     * 直到真正调支付宝签名时才报错。
     * </p>
     * @param cipherText Base64(IV + 密文)
     * @return 明文密钥；输入为空、主密钥缺失、解密失败或结果不是密钥时返回空串
     */
    public String decrypt(String cipherText) {
        if (StrUtil.isBlank(cipherText)) {
            return "";
        }
        String secret = resolveMasterSecret();
        if (StrUtil.isBlank(secret)) {
            return "";
        }
        try {
            byte[] payload = Base64.getDecoder().decode(cipherText);
            if (payload.length <= IV_LENGTH) {
                return "";
            }
            byte[] iv = new byte[IV_LENGTH];
            byte[] cipher = new byte[payload.length - IV_LENGTH];
            System.arraycopy(payload, 0, iv, 0, IV_LENGTH);
            System.arraycopy(payload, IV_LENGTH, cipher, 0, cipher.length);
            AES aes = new AES(Mode.CBC, Padding.PKCS5Padding, DigestUtil.sha256(StrUtil.utf8Bytes(secret)), iv);
            String plain = new String(aes.decrypt(cipher), StandardCharsets.UTF_8);
            return looksLikeKey(plain) ? plain : "";
        } catch (RuntimeException e) {
            return "";
        }
    }

    /**
     * 判断解密结果像不像一把密钥：去掉头尾空白后必须全是 Base64 字符且有足够长度。
     * <p>
     * 换了主密钥或密文列里被写入明文时，AES 解出来的只是随机字节，
     * 偶尔还能碰巧通过 PKCS5 填充校验，这里再挡一道，避免把乱码当成"已配置"的密钥。
     * </p>
     * @param value 解密得到的文本
     * @return 像密钥时返回 true
     */
    private static boolean looksLikeKey(String value) {
        String normalized = stripPem(value);
        return normalized.length() >= MIN_PLAIN_KEY_LENGTH && BASE64_PATTERN.matcher(normalized).matches();
    }

    /**
     * 判断一段文本本身是否已经是明文 RSA 密钥（PEM 头尾可有可无）。
     * <p>
     * 用于兼容直接写进密文列的历史明文密钥：AES 密文是随机字节，不会解析成 DER 序列，
     * 因此用「Base64 解出来是完整 DER SEQUENCE」来区分明文密钥与密文，避免把换了主密钥的旧密文误当明文再加密一次。
     * </p>
     * @param value 待判断的文本
     * @return 是明文密钥时返回 true
     */
    public static boolean looksLikePlainKey(String value) {
        if (StrUtil.isBlank(value)) {
            return false;
        }
        if (!looksLikeKey(value)) {
            return false;
        }
        try {
            byte[] der = Base64.getDecoder().decode(stripPem(value));
            return isCompleteDerSequence(der);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 去掉 PEM 头尾与所有空白，支付宝 SDK 需要纯 Base64 内容。
     * @param key 原始密钥
     * @return 纯 Base64 密钥；入参为空时返回空串
     */
    public static String stripPem(String key) {
        if (StrUtil.isBlank(key)) {
            return "";
        }
        return key.replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replace("-----BEGIN RSA PRIVATE KEY-----", "")
                .replace("-----END RSA PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
    }

    /**
     * 判断字节串是否为长度自洽的 DER SEQUENCE，RSA 密钥的 DER 编码都以 0x30 开头且长度字段恰好覆盖整体。
     * @param der 待判断字节
     * @return 是完整 DER SEQUENCE 时返回 true
     */
    private static boolean isCompleteDerSequence(byte[] der) {
        if (der.length < 3 || (der[0] & 0xFF) != 0x30) {
            return false;
        }
        int lengthByte = der[1] & 0xFF;
        if ((lengthByte & 0x80) == 0) {
            return lengthByte == der.length - 2;
        }
        int lengthBytes = lengthByte & 0x7F;
        if (lengthBytes < 1 || lengthBytes > 3 || der.length < 2 + lengthBytes) {
            return false;
        }
        int declared = 0;
        for (int i = 0; i < lengthBytes; i++) {
            declared = (declared << 8) | (der[2 + i] & 0xFF);
        }
        return declared == der.length - 2 - lengthBytes;
    }

    /**
     * 解析主密钥：优先环境变量，其次主密钥文件（不存在则生成）。
     * @return 主密钥明文；都不可用时返回空串
     */
    private String resolveMasterSecret() {
        String cached = masterSecret;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (masterSecret != null) {
                return masterSecret;
            }
            String fromEnv = StrUtil.trimToEmpty(payProperties.getSecretKey());
            if (!fromEnv.isEmpty()) {
                masterSecretSource = SOURCE_ENVIRONMENT;
                masterSecret = fromEnv;
                return masterSecret;
            }
            String fromFile = readOrCreateKeyFile();
            if (!fromFile.isEmpty()) {
                masterSecretSource = SOURCE_FILE;
                masterSecret = fromFile;
                return masterSecret;
            }
            masterSecretSource = SOURCE_NONE;
            masterSecret = "";
            return masterSecret;
        }
    }

    /**
     * 读取主密钥文件，不存在时生成并写入。
     * <p>
     * 主密钥只用于加密数据库里的支付密钥，因此放在数据库之外的本地文件即可；
     * 文件创建失败时退化为不可用，由调用方给出明确提示，不会静默明文落库。
     * </p>
     * @return 主密钥；无法读取或创建时返回空串
     */
    private String readOrCreateKeyFile() {
        String configured = StrUtil.blankToDefault(payProperties.getSecretKeyFile(), "./data/pay-master.key");
        Path path;
        try {
            path = Paths.get(configured).toAbsolutePath().normalize();
        } catch (RuntimeException e) {
            log.error("主密钥文件路径非法：{}", configured);
            return "";
        }
        try {
            if (Files.isRegularFile(path)) {
                String existing = StrUtil.trimToEmpty(Files.readString(path, StandardCharsets.UTF_8));
                if (!existing.isEmpty()) {
                    return existing;
                }
            }
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            byte[] raw = new byte[MASTER_KEY_BYTES];
            RANDOM.nextBytes(raw);
            String generated = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
            Files.writeString(path, generated + System.lineSeparator(), StandardCharsets.UTF_8);
            log.warn("未配置 PAY_SECRET_KEY，已自动生成主密钥文件 {}。请妥善备份并限制该文件权限；生产环境建议改用环境变量注入。",
                    path);
            return generated;
        } catch (IOException e) {
            log.error("主密钥文件读写失败 {}：{}", path, e.getMessage());
            return "";
        }
    }
}
