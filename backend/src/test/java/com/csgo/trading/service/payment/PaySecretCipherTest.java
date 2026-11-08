package com.csgo.trading.service.payment;

import com.csgo.trading.config.properties.PayProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPairGenerator;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link PaySecretCipher} 的加解密与主密钥解析测试。
 * <p>
 * 覆盖：往返一致、随机 IV、主密码不匹配不误用、异常输入不抛异常、
 * 环境变量优先、未配置环境变量时自动生成并复用主密钥文件、主密钥文件不可写时拒绝加密。
 * 全部为纯内存与临时目录操作，不依赖数据库与网络。
 * </p>
 */
class PaySecretCipherTest {

    private static final String MASTER_SECRET = "unit-test-master-secret";
    private static final String SAMPLE_KEY = "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC7VJTUt9Us8cKj\n"
            + "MzEfYyjiWA4R4/M2bS1GB4t7NXp98C3SC6dVMvDuictGeurT8jNbvJZHtCSuYEvu\n"
            + "NMoSfm76oqFvAp8Gy0iz5sxjZmSnXyCdPEovGhLa0VzMaQ8s+CLOyS56YyCFGeJZ";

    /**
     * 构造使用环境变量方式主密钥的加密器。
     * @param secret 主密钥
     * @param keyFile 主密钥文件路径
     * @return 加密器实例
     */
    private PaySecretCipher cipherWith(String secret, Path keyFile) {
        PayProperties properties = new PayProperties();
        properties.setSecretKey(secret);
        properties.setSecretKeyFile(keyFile.toString());
        return new PaySecretCipher(properties);
    }

    @Test
    @DisplayName("加密后能解密回原文")
    void encryptThenDecryptReturnsOriginal(@TempDir Path tempDir) {
        PaySecretCipher cipher = cipherWith(MASTER_SECRET, tempDir.resolve("master.key"));

        String encrypted = cipher.encrypt(SAMPLE_KEY);

        assertEquals(SAMPLE_KEY, cipher.decrypt(encrypted));
        assertEquals(PaySecretCipher.SOURCE_ENVIRONMENT, cipher.secretSource());
    }

    @Test
    @DisplayName("同一明文两次加密结果不同，避免密文可比较")
    void sameKeyProducesDifferentCipherText(@TempDir Path tempDir) {
        PaySecretCipher cipher = cipherWith(MASTER_SECRET, tempDir.resolve("master.key"));

        String first = cipher.encrypt(SAMPLE_KEY);
        String second = cipher.encrypt(SAMPLE_KEY);

        assertNotEquals(first, second);
        assertEquals(SAMPLE_KEY, cipher.decrypt(first));
        assertEquals(SAMPLE_KEY, cipher.decrypt(second));
    }

    @Test
    @DisplayName("主密钥不一致时解密返回空，不会误用错密钥")
    void wrongMasterSecretCannotDecrypt(@TempDir Path tempDir) {
        String encrypted = cipherWith(MASTER_SECRET, tempDir.resolve("a.key")).encrypt(SAMPLE_KEY);

        assertTrue(cipherWith("another-master-secret", tempDir.resolve("b.key")).decrypt(encrypted).isEmpty());
    }

    @Test
    @DisplayName("空值和非法密文安全返回空串")
    void blankOrInvalidCipherReturnsEmpty(@TempDir Path tempDir) {
        PaySecretCipher cipher = cipherWith(MASTER_SECRET, tempDir.resolve("master.key"));

        assertTrue(cipher.decrypt(null).isEmpty());
        assertTrue(cipher.decrypt("").isEmpty());
        assertTrue(cipher.decrypt("not-a-valid-cipher").isEmpty());
    }

    @Test
    @DisplayName("未配置环境变量时自动生成主密钥文件，重启后仍能解密")
    void generatesAndReusesMasterKeyFile(@TempDir Path tempDir) {
        Path keyFile = tempDir.resolve("nested/master.key");
        PaySecretCipher first = cipherWith("", keyFile);
        assertTrue(first.enabled());
        assertEquals(PaySecretCipher.SOURCE_FILE, first.secretSource());

        String encrypted = first.encrypt(SAMPLE_KEY);
        assertTrue(Files.isRegularFile(keyFile), "主密钥文件应已生成");

        PaySecretCipher restarted = cipherWith("", keyFile);
        assertEquals(SAMPLE_KEY, restarted.decrypt(encrypted), "重启后应复用同一个主密钥");
        assertEquals(PaySecretCipher.SOURCE_FILE, restarted.secretSource());
    }

    @Test
    @DisplayName("环境变量优先于主密钥文件")
    void environmentSecretWinsOverFile(@TempDir Path tempDir) {
        Path keyFile = tempDir.resolve("master.key");
        String encryptedByFile = cipherWith("", keyFile).encrypt(SAMPLE_KEY);

        PaySecretCipher withEnv = cipherWith(MASTER_SECRET, keyFile);

        assertEquals(PaySecretCipher.SOURCE_ENVIRONMENT, withEnv.secretSource());
        assertTrue(withEnv.decrypt(encryptedByFile).isEmpty(), "环境变量生效后不应能用文件主密钥解出的密文");
        assertEquals(SAMPLE_KEY, withEnv.decrypt(withEnv.encrypt(SAMPLE_KEY)));
    }

    @Test
    @DisplayName("主密钥文件不可写时视为不可用并拒绝加密")
    void unwritableKeyFileRejectsEncrypt(@TempDir Path tempDir) throws Exception {
        Path blocker = tempDir.resolve("blocker");
        Files.writeString(blocker, "not-a-directory");
        PaySecretCipher cipher = cipherWith("", blocker.resolve("master.key"));

        assertFalse(cipher.enabled());
        assertEquals(PaySecretCipher.SOURCE_NONE, cipher.secretSource());
        assertThrows(IllegalStateException.class, () -> cipher.encrypt(SAMPLE_KEY));
        assertTrue(cipher.decrypt("any-cipher-text").isEmpty());
    }

    @Test
    @DisplayName("密文列被直接写入明文密钥时解密返回空，不会当成有效密文")
    void plainKeyInCipherColumnDecryptsToEmpty(@TempDir Path tempDir) throws Exception {
        PaySecretCipher cipher = cipherWith(MASTER_SECRET, tempDir.resolve("master.key"));

        assertTrue(cipher.decrypt(newPlainKey()).isEmpty());
        assertTrue(cipher.decrypt(SAMPLE_KEY).isEmpty());
    }

    @Test
    @DisplayName("能识别明文 RSA 密钥，且不会把真正的密文误判成明文")
    void distinguishesPlainKeyFromCipherText(@TempDir Path tempDir) throws Exception {
        PaySecretCipher cipher = cipherWith(MASTER_SECRET, tempDir.resolve("master.key"));
        String plainKey = newPlainKey();

        assertTrue(PaySecretCipher.looksLikePlainKey(plainKey));
        assertTrue(PaySecretCipher.looksLikePlainKey("-----BEGIN PRIVATE KEY-----\n" + plainKey + "\n-----END PRIVATE KEY-----"));
        assertFalse(PaySecretCipher.looksLikePlainKey(cipher.encrypt(plainKey)), "AES 密文不应被当成明文密钥");
        assertFalse(PaySecretCipher.looksLikePlainKey("not-a-key"));
        assertFalse(PaySecretCipher.looksLikePlainKey(""));
    }

    @Test
    @DisplayName("去 PEM 头尾后可直接交给支付宝 SDK")
    void stripPemRemovesHeadersAndWhitespace() {
        String pem = "-----BEGIN PRIVATE KEY-----\nAAAABBBB\nCCCCDDDD\n-----END PRIVATE KEY-----";

        assertEquals("AAAABBBBCCCCDDDD", PaySecretCipher.stripPem(pem));
        assertEquals("", PaySecretCipher.stripPem(null));
        assertEquals("MIIEvQ", PaySecretCipher.stripPem("MIIEvQ"));
    }

    /**
     * 生成一把真实的 2048 位 RSA 私钥的 Base64（无 PEM 头尾），与库里明文密钥格式一致。
     * @return PKCS#8 Base64 私钥
     * @throws Exception 密钥算法不可用时
     */
    private String newPlainKey() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return Base64.getEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded());
    }
}
