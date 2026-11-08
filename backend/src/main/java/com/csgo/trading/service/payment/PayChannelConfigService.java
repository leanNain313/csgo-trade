package com.csgo.trading.service.payment;

import cn.hutool.core.util.StrUtil;
import com.alipay.api.AlipayClient;
import com.alipay.api.AlipayConfig;
import com.alipay.api.DefaultAlipayClient;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.csgo.trading.config.properties.PayProperties;
import com.csgo.trading.dto.payment.PayChannelConfigSaveDTO;
import com.csgo.trading.entity.payment.PayChannelConfig;
import com.csgo.trading.mapper.payment.PayChannelConfigMapper;
import com.csgo.trading.vo.payment.PayChannelConfigVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 支付渠道配置读取、密钥解析与支付宝客户端构建。
 * <p>
 * AppID、网关、回调地址与密钥密文都来自配置表，管理员可在后台直接维护密钥。
 * 密钥解析顺序：后台保存的密文解密成功即用，密文列被直接写入明文时按明文兜底，
 * 都没有时回退到部署环境变量。两者都缺失视为未配置，支付入口直接拒绝，避免拿不完整的配置去打网关。
 * 启动时会把库里的明文密钥重新加密写回，保证后台始终显示"已配置"，也避免明文长期留在数据库里。
 * 客户端按配置摘要缓存，配置或密钥变化后自动重建。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayChannelConfigService {

    private final PayChannelConfigMapper payChannelConfigMapper;
    private final PayProperties payProperties;
    private final PaySecretCipher paySecretCipher;

    /** 最近一次构建的客户端，配置摘要变化时重建 */
    private volatile CachedClient cachedClient;

    /**
     * 读取支付宝渠道配置，不判断是否启用。
     * @return 渠道配置
     * @throws IllegalStateException 配置表里没有该渠道时
     */
    public PayChannelConfig requireConfig() {
        PayChannelConfig config = payChannelConfigMapper.selectOne(new LambdaQueryWrapper<PayChannelConfig>()
                .eq(PayChannelConfig::getChannelCode, PayChannelConfig.CHANNEL_ALIPAY)
                .last("LIMIT 1"));
        if (config == null) {
            throw new IllegalStateException("支付渠道尚未配置，请联系管理员");
        }
        return config;
    }

    /**
     * 判断当前是否可以拉起支付：总开关打开、渠道启用、AppID 与两个密钥都已配置。
     * @return 可用时返回 true
     */
    public boolean ready() {
        if (!payProperties.isEnabled()) {
            return false;
        }
        PayChannelConfig config;
        try {
            config = requireConfig();
        } catch (RuntimeException e) {
            return false;
        }
        if (config.getEnabled() == null || config.getEnabled() != 1 || StrUtil.isBlank(config.getAppId())) {
            return false;
        }
        return !resolvePrivateKey(config).isEmpty() && !resolvePublicKey(config).isEmpty();
    }

    /**
     * 构建并复用支付宝客户端。
     * @return SDK 客户端
     * @throws IllegalStateException 支付未开放或密钥缺失时
     */
    public AlipayClient requireClient() {
        if (!payProperties.isEnabled()) {
            throw new IllegalStateException("支付功能已关闭");
        }
        PayChannelConfig config = requireConfig();
        if (config.getEnabled() == null || config.getEnabled() != 1) {
            throw new IllegalStateException("支付渠道已停用");
        }
        String privateKey = resolvePrivateKey(config);
        String publicKey = resolvePublicKey(config);
        if (StrUtil.isBlank(config.getAppId()) || privateKey.isEmpty() || publicKey.isEmpty()) {
            throw new IllegalStateException("支付密钥未配置完整，暂不能发起支付");
        }
        String charset = StrUtil.blankToDefault(config.getCharset(), "UTF-8");
        String signType = StrUtil.blankToDefault(config.getSignType(), "RSA2");
        String digest = config.getAppId() + '|' + config.getGatewayUrl() + '|' + charset + '|' + signType
                + '|' + privateKey.hashCode() + '|' + publicKey.hashCode();
        CachedClient current = cachedClient;
        if (current != null && current.digest().equals(digest)) {
            return current.client();
        }
        AlipayConfig alipayConfig = new AlipayConfig();
        alipayConfig.setServerUrl(config.getGatewayUrl());
        alipayConfig.setAppId(config.getAppId());
        alipayConfig.setPrivateKey(privateKey);
        alipayConfig.setAlipayPublicKey(publicKey);
        alipayConfig.setFormat("json");
        alipayConfig.setCharset(charset);
        alipayConfig.setSignType(signType);
        AlipayClient client;
        try {
            client = new DefaultAlipayClient(alipayConfig);
        } catch (Exception e) {
            log.error("初始化支付宝客户端失败: {}", e.getMessage());
            throw new IllegalStateException("支付配置有误，暂不能发起支付");
        }
        cachedClient = new CachedClient(digest, client);
        log.info("支付宝客户端已按渠道配置初始化，环境={}，appId={}，密钥来源={}",
                config.getEnvironment(), maskAppId(config.getAppId()), keySource(config));
        return client;
    }

    /**
     * 校验签名用的支付宝公钥，与客户端构建使用同一份配置。
     * @return 公钥原文
     */
    public String publicKey() {
        return resolvePublicKey(requireConfig());
    }

    /**
     * 读取渠道配置用于后台展示。密钥只回报是否已配置，绝不下发明文或密文。
     * @return 配置展示对象
     */
    public PayChannelConfigVO describe() {
        PayChannelConfig config = requireConfig();
        PayChannelConfigVO vo = new PayChannelConfigVO();
        vo.setChannelCode(config.getChannelCode());
        vo.setEnvironment(config.getEnvironment());
        vo.setAppId(config.getAppId());
        vo.setGatewayUrl(config.getGatewayUrl());
        vo.setNotifyUrl(config.getNotifyUrl());
        vo.setReturnUrl(config.getReturnUrl());
        vo.setSignType(config.getSignType());
        vo.setCharset(config.getCharset());
        vo.setEnabled(config.getEnabled());
        vo.setUpdatedBy(config.getUpdatedBy());
        vo.setUpdateTime(config.getUpdateTime());
        vo.setPrivateKeyConfigured(!resolvePrivateKey(config).isEmpty());
        vo.setPublicKeyConfigured(!resolvePublicKey(config).isEmpty());
        vo.setKeySource(keySource(config));
        vo.setSecretKeyConfigured(paySecretCipher.enabled());
        vo.setSecretKeySource(paySecretCipher.secretSource());
        List<String> blockers = readyBlockers(config);
        vo.setReadyBlockers(blockers);
        vo.setReadyWarnings(readyWarnings(config));
        vo.setReady(blockers.isEmpty());
        return vo;
    }

    /**
     * 列出硬性阻塞项：只要有一条存在，会员中心就不允许下单。
     * @param config 渠道配置
     * @return 未满足的条件；为空表示可用
     */
    private List<String> readyBlockers(PayChannelConfig config) {
        List<String> blockers = new ArrayList<>();
        if (!payProperties.isEnabled()) {
            blockers.add("支付总开关已关闭（环境变量 PAY_ENABLED）");
        }
        if (config.getEnabled() == null || config.getEnabled() != 1) {
            blockers.add("渠道未启用：请打开上方「启用状态」开关后保存");
        }
        if (StrUtil.isBlank(config.getAppId())) {
            blockers.add("未填写支付宝 AppID");
        }
        if (resolvePrivateKey(config).isEmpty()) {
            blockers.add("未配置应用私钥");
        }
        if (resolvePublicKey(config).isEmpty()) {
            blockers.add("未配置支付宝公钥");
        }
        return blockers;
    }

    /**
     * 列出不影响下单、但会影响支付体验的提醒项，例如仍是占位地址。
     * <p>
     * 未替换异步通知地址时，支付结果只能依赖支付页主动查单确认；
     * 未替换回跳地址时，支付宝付完会跳到示例站点。
     * </p>
     * @param config 渠道配置
     * @return 提醒项
     */
    private List<String> readyWarnings(PayChannelConfig config) {
        List<String> warnings = new ArrayList<>();
        if (isPlaceholderUrl(config.getNotifyUrl())) {
            warnings.add("异步通知地址还是示例地址，支付宝无法回调：支付结果只能靠支付页主动查单确认");
        }
        if (isPlaceholderUrl(config.getReturnUrl())) {
            warnings.add("同步回跳地址还是示例地址，付完款会跳到 example.com，请改成你的前端地址");
        }
        return warnings;
    }

    /**
     * 判断地址是否还是初始化脚本里的占位值。
     * @param url 待检查地址
     * @return 占位地址返回 true
     */
    private boolean isPlaceholderUrl(String url) {
        return StrUtil.isNotBlank(url) && url.contains("example.com");
    }

    /**
     * 保存渠道配置，含可选的密钥。密钥用主密钥加密后落库，前端不回显。
     * <p>
     * 密钥字段为空白表示保持原值；勾选清除则删除库中密文并回退到环境变量。
     * 未配置主密码时不允许在后台保存密钥，避免明文或弱加密落库。
     * </p>
     * @param dto 配置内容
     * @param operatorId 操作管理员 ID
     * @return 保存后的配置展示对象
     */
    public PayChannelConfigVO save(PayChannelConfigSaveDTO dto, Long operatorId) {
        if (!PayChannelConfig.ENV_SANDBOX.equals(dto.getEnvironment())
                && !PayChannelConfig.ENV_PRODUCTION.equals(dto.getEnvironment())) {
            throw new RuntimeException("运行环境只支持 SANDBOX 或 PRODUCTION");
        }
        String notifyUrl = StrUtil.trimToEmpty(dto.getNotifyUrl());
        if (!notifyUrl.startsWith("http://") && !notifyUrl.startsWith("https://")) {
            throw new RuntimeException("异步通知地址需以 http:// 或 https:// 开头");
        }
        PayChannelConfig existing;
        try {
            existing = requireConfig();
        } catch (RuntimeException e) {
            existing = null;
        }
        LocalDateTime now = LocalDateTime.now();
        PayChannelConfig entity = new PayChannelConfig();
        entity.setChannelCode(PayChannelConfig.CHANNEL_ALIPAY);
        entity.setEnvironment(dto.getEnvironment());
        entity.setAppId(dto.getAppId().trim());
        entity.setGatewayUrl(dto.getGatewayUrl().trim());
        entity.setNotifyUrl(notifyUrl);
        entity.setReturnUrl(dto.getReturnUrl().trim());
        entity.setSignType(StrUtil.blankToDefault(dto.getSignType(), "RSA2"));
        entity.setCharset(StrUtil.blankToDefault(dto.getCharset(), "UTF-8"));
        entity.setEnabled(dto.getEnabled() == null ? 0 : dto.getEnabled());
        entity.setUpdatedBy(operatorId);
        entity.setUpdateTime(now);
        entity.setAppPrivateKeyCipher(resolveCipher(dto.getAppPrivateKey(), dto.isClearKeys(),
                existing == null ? null : existing.getAppPrivateKeyCipher(), "应用私钥"));
        entity.setAlipayPublicKeyCipher(resolveCipher(dto.getAlipayPublicKey(), dto.isClearKeys(),
                existing == null ? null : existing.getAlipayPublicKeyCipher(), "支付宝公钥"));
        if (existing == null) {
            entity.setCreateTime(now);
            payChannelConfigMapper.insert(entity);
        } else {
            applyUpdate(existing.getId(), entity, dto.isClearKeys());
        }
        cachedClient = null;
        return describe();
    }

    /**
     * 取渠道字符集，验签需要与下单保持一致。
     * @return 字符集
     */
    public String charset() {
        return StrUtil.blankToDefault(requireConfig().getCharset(), "UTF-8");
    }

    /**
     * 取签名算法，验签需要与下单保持一致。
     * @return 签名算法
     */
    public String signType() {
        return StrUtil.blankToDefault(requireConfig().getSignType(), "RSA2");
    }

    /**
     * 解析应用私钥：库里密文优先，解密为空时回退环境变量。
     * @param config 渠道配置
     * @return 归一化后的私钥
     */
    private String resolvePrivateKey(PayChannelConfig config) {
        String fromDb = dbKey(config.getAppPrivateKeyCipher());
        if (!fromDb.isEmpty()) {
            return fromDb;
        }
        return normalizeKey(payProperties.getAppPrivateKey());
    }

    /**
     * 解析支付宝公钥：库里密文优先，解密为空时回退环境变量。
     * @param config 渠道配置
     * @return 归一化后的公钥
     */
    private String resolvePublicKey(PayChannelConfig config) {
        String fromDb = dbKey(config.getAlipayPublicKeyCipher());
        if (!fromDb.isEmpty()) {
            return fromDb;
        }
        return normalizeKey(payProperties.getAlipayPublicKey());
    }

    /**
     * 从库里的密钥列取值：先按密文解密，解不出来再看是不是被直接写成了明文密钥。
     * <p>
     * 密文列可能被 SQL 直接写入明文（历史数据或手工导入），此时 AES 解密必然失败。
     * 这类值本身就能当密钥用，先兜底保证支付可用，再由启动时的迁移把它们重新加密回去。
     * </p>
     * @param stored 库中原始值
     * @return 归一化后的密钥；无法识别时返回空串
     */
    private String dbKey(String stored) {
        String decrypted = normalizeKey(paySecretCipher.decrypt(stored));
        if (!decrypted.isEmpty()) {
            return decrypted;
        }
        return PaySecretCipher.looksLikePlainKey(stored) ? normalizeKey(stored) : "";
    }

    /**
     * 密钥来源说明，便于后台判断当前生效的是库里密钥还是环境变量。
     * @param config 渠道配置
     * @return DATABASE / ENVIRONMENT / NONE / MIXED
     */
    private String keySource(PayChannelConfig config) {
        boolean privateFromDb = !dbKey(config.getAppPrivateKeyCipher()).isEmpty();
        boolean publicFromDb = !dbKey(config.getAlipayPublicKeyCipher()).isEmpty();
        boolean privateFromEnv = !normalizeKey(payProperties.getAppPrivateKey()).isEmpty();
        boolean publicFromEnv = !normalizeKey(payProperties.getAlipayPublicKey()).isEmpty();
        boolean hasPrivate = privateFromDb || privateFromEnv;
        boolean hasPublic = publicFromDb || publicFromEnv;
        if (!hasPrivate && !hasPublic) {
            return "NONE";
        }
        if (privateFromDb && publicFromDb) {
            return "DATABASE";
        }
        if (!privateFromDb && !publicFromDb) {
            return "ENVIRONMENT";
        }
        return "MIXED";
    }

    /**
     * 计算要落库的密钥密文。
     * @param plain 请求里提交的明文密钥，空白表示不改动
     * @param clear 是否清空库中密钥
     * @param existingCipher 现有密文
     * @param label 字段名，用于错误提示
     * @return 新的密文；保持原值或清空时返回对应结果
     */
    private String resolveCipher(String plain, boolean clear, String existingCipher, String label) {
        if (clear) {
            return null;
        }
        if (StrUtil.isBlank(plain)) {
            return existingCipher;
        }
        if (!paySecretCipher.enabled()) {
            throw new RuntimeException("主密钥不可用，无法保存" + label
                    + "。请配置环境变量 PAY_SECRET_KEY，或确保 " + payProperties.getSecretKeyFile() + " 可写");
        }
        String normalized = normalizeKey(plain);
        if (normalized.length() < 100) {
            throw new RuntimeException(label + "格式不正确，请粘贴完整密钥");
        }
        return paySecretCipher.encrypt(normalized);
    }

    /**
     * 更新配置。清除密钥时需要显式把列写成 NULL，故不用全量 updateById。
     * @param id 主键
     * @param entity 新值
     * @param clearKeys 是否清空密钥
     */
    private void applyUpdate(Long id, PayChannelConfig entity, boolean clearKeys) {
        LambdaUpdateWrapper<PayChannelConfig> wrapper = new LambdaUpdateWrapper<PayChannelConfig>()
                .eq(PayChannelConfig::getId, id)
                .set(PayChannelConfig::getEnvironment, entity.getEnvironment())
                .set(PayChannelConfig::getAppId, entity.getAppId())
                .set(PayChannelConfig::getGatewayUrl, entity.getGatewayUrl())
                .set(PayChannelConfig::getNotifyUrl, entity.getNotifyUrl())
                .set(PayChannelConfig::getReturnUrl, entity.getReturnUrl())
                .set(PayChannelConfig::getSignType, entity.getSignType())
                .set(PayChannelConfig::getCharset, entity.getCharset())
                .set(PayChannelConfig::getEnabled, entity.getEnabled())
                .set(PayChannelConfig::getUpdatedBy, entity.getUpdatedBy())
                .set(PayChannelConfig::getUpdateTime, entity.getUpdateTime());
        if (clearKeys) {
            wrapper.set(PayChannelConfig::getAppPrivateKeyCipher, null)
                    .set(PayChannelConfig::getAlipayPublicKeyCipher, null);
        } else {
            if (entity.getAppPrivateKeyCipher() != null) {
                wrapper.set(PayChannelConfig::getAppPrivateKeyCipher, entity.getAppPrivateKeyCipher());
            }
            if (entity.getAlipayPublicKeyCipher() != null) {
                wrapper.set(PayChannelConfig::getAlipayPublicKeyCipher, entity.getAlipayPublicKeyCipher());
            }
        }
        payChannelConfigMapper.update(null, wrapper);
    }

    /**
     * 去掉 PEM 头尾和换行，SDK 需要纯 Base64 内容。
     * @param key 原始密钥
     * @return 处理后的密钥
     */
    private String normalizeKey(String key) {
        return PaySecretCipher.stripPem(key);
    }

    /**
     * 把密文列里被直接写入的明文密钥就地重新加密，避免每次都被判成"未配置"。
     * <p>
     * 只处理「确实解不出来、且本身是明文 RSA 密钥」的列，能正常解密的密文与空值一律不动；
     * 没有主密钥时跳过，绝不把明文落回库里。
     * </p>
     * @return 被重新加密的列数
     */
    public int migratePlainKeys() {
        PayChannelConfig config;
        try {
            config = requireConfig();
        } catch (RuntimeException e) {
            return 0;
        }
        String privateCipher = encryptIfPlainText(config.getAppPrivateKeyCipher());
        String publicCipher = encryptIfPlainText(config.getAlipayPublicKeyCipher());
        if (privateCipher == null && publicCipher == null) {
            return 0;
        }
        LambdaUpdateWrapper<PayChannelConfig> wrapper = new LambdaUpdateWrapper<PayChannelConfig>()
                .eq(PayChannelConfig::getId, config.getId());
        int migrated = 0;
        if (privateCipher != null) {
            wrapper.set(PayChannelConfig::getAppPrivateKeyCipher, privateCipher);
            migrated++;
        }
        if (publicCipher != null) {
            wrapper.set(PayChannelConfig::getAlipayPublicKeyCipher, publicCipher);
            migrated++;
        }
        payChannelConfigMapper.update(null, wrapper);
        cachedClient = null;
        log.warn("支付渠道密钥列中发现明文，已用主密钥重新加密并写回库，共 {} 处。明文密钥来自直接写库，请改用后台「支付管理 - 渠道配置」维护。",
                migrated);
        return migrated;
    }

    /**
     * 启动后自动把历史明文密钥迁移成密文，失败只记日志，不影响启动。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void migratePlainKeysOnStartup() {
        try {
            migratePlainKeys();
        } catch (RuntimeException e) {
            log.error("支付密钥明文迁移失败：{}", e.getMessage());
        }
    }

    /**
     * 若列值本身是明文密钥则加密，其余情况返回 null 表示不处理。
     * <p>
     * 只有在主密钥来自环境变量时才自动迁移：主密钥若是本地自动生成的密钥文件，
     * 迁移出来的密文换到别的机器/容器就解不开了，那种情况只提示，不动数据。
     * </p>
     * @param stored 库中原始值
     * @return 新的密文；无需处理时返回 null
     */
    private String encryptIfPlainText(String stored) {
        if (!PaySecretCipher.looksLikePlainKey(stored)) {
            return null;
        }
        if (!paySecretCipher.enabled()) {
            log.warn("库中存在明文支付密钥，但主密钥不可用，暂不加密。请配置 PAY_SECRET_KEY 或确保 {} 可写。",
                    payProperties.getSecretKeyFile());
            return null;
        }
        if (!PaySecretCipher.SOURCE_ENVIRONMENT.equals(paySecretCipher.secretSource())) {
            log.warn("库中存在明文支付密钥，但主密钥来自本地文件 {}，加密后其它环境将无法解密，暂不改写。"
                            + "请先为所有环境配置同一个 PAY_SECRET_KEY 再重启。",
                    payProperties.getSecretKeyFile());
            return null;
        }
        return paySecretCipher.encrypt(normalizeKey(stored));
    }

    /**
     * 日志里只保留 AppID 首尾，减少敏感信息外泄。
     * @param appId AppID
     * @return 脱敏后的 AppID
     */
    private String maskAppId(String appId) {
        if (appId == null || appId.length() <= 8) {
            return appId;
        }
        return appId.substring(0, 4) + "****" + appId.substring(appId.length() - 4);
    }

    /**
     * 客户端及其配置摘要。
     * @param digest 配置摘要
     * @param client 支付宝客户端
     */
    private record CachedClient(String digest, AlipayClient client) {
    }
}
