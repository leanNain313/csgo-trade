package com.csgo.trading.service.payment;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.csgo.trading.config.properties.PayProperties;
import com.csgo.trading.entity.payment.PayChannelConfig;
import com.csgo.trading.mapper.payment.PayChannelConfigMapper;
import com.csgo.trading.vo.payment.PayChannelConfigVO;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link PayChannelConfigService} 对历史明文密钥的兼容与迁移测试。
 * <p>
 * 覆盖：密文列被直接写入明文时后台仍显示"已配置"且支付可用、启动迁移把明文重新加密写回、
 * 正常密文与空值不被重复处理。全部使用 Mock Mapper 与真实加解密器，不连数据库。
 * </p>
 */
class PayChannelConfigServiceTest {

    private static final String MASTER_SECRET = "unit-test-master-secret";

    private PayChannelConfigMapper mapper;
    private PaySecretCipher cipher;
    private PayChannelConfigService service;
    private PayChannelConfig config;

    /**
     * 准备一条「密钥列里写的是明文」的渠道配置。
     */
    @BeforeEach
    void setUp() throws Exception {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), ""), PayChannelConfig.class);

        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair keyPair = generator.generateKeyPair();
        String plainPrivate = Base64.getEncoder().encodeToString(keyPair.getPrivate().getEncoded());
        String plainPublic = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());

        config = new PayChannelConfig();
        config.setId(1L);
        config.setChannelCode(PayChannelConfig.CHANNEL_ALIPAY);
        config.setEnvironment(PayChannelConfig.ENV_SANDBOX);
        config.setAppId("9021000157643157");
        config.setGatewayUrl("https://openapi-sandbox.dl.alipaydev.com/gateway.do");
        config.setNotifyUrl("https://example.com/api/pay/notify/alipay");
        config.setReturnUrl("https://example.com/member");
        config.setSignType("RSA2");
        config.setCharset("UTF-8");
        config.setEnabled(1);
        config.setAppPrivateKeyCipher(plainPrivate);
        config.setAlipayPublicKeyCipher(plainPublic);

        PayProperties properties = new PayProperties();
        properties.setSecretKey(MASTER_SECRET);
        cipher = new PaySecretCipher(properties);

        mapper = mock(PayChannelConfigMapper.class);
        when(mapper.selectOne(any())).thenReturn(config);
        service = new PayChannelConfigService(mapper, properties, cipher);
    }

    @Test
    @DisplayName("库里是明文密钥时后台显示已配置，不需要管理员重新粘贴")
    void plainTextKeysAreTreatedAsConfigured() {
        PayChannelConfigVO vo = service.describe();

        assertTrue(vo.getPrivateKeyConfigured(), "明文私钥应被视为已配置");
        assertTrue(vo.getPublicKeyConfigured(), "明文公钥应被视为已配置");
        assertEquals("DATABASE", vo.getKeySource());
        assertTrue(vo.getReady(), "密钥齐全时支付应可用");
        assertFalse(vo.getReadyBlockers().contains("未配置应用私钥"));
        assertFalse(vo.getReadyBlockers().contains("未配置支付宝公钥"));
    }

    @Test
    @DisplayName("启动迁移把明文密钥重新加密写回库")
    @SuppressWarnings("unchecked")
    void migrationReEncryptsPlainTextKeys() {
        int migrated = service.migratePlainKeys();

        assertEquals(2, migrated);
        ArgumentCaptor<Wrapper<PayChannelConfig>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(mapper).update(isNull(), captor.capture());
        List<String> stored = ((LambdaUpdateWrapper<PayChannelConfig>) captor.getValue())
                .getParamNameValuePairs().values().stream()
                .filter(value -> value instanceof String)
                .map(String.class::cast)
                .toList();

        assertEquals(2, stored.size(), "应写入两列密文");
        for (String value : stored) {
            assertFalse(PaySecretCipher.looksLikePlainKey(value), "写回库的必须是密文");
        }
        assertTrue(stored.stream().anyMatch(value -> cipher.decrypt(value).equals(
                PaySecretCipher.stripPem(config.getAppPrivateKeyCipher()))), "私钥密文应能解回原明文");
        assertTrue(stored.stream().anyMatch(value -> cipher.decrypt(value).equals(
                PaySecretCipher.stripPem(config.getAlipayPublicKeyCipher()))), "公钥密文应能解回原明文");
    }

    @Test
    @DisplayName("密钥已是密文时迁移不重复处理")
    void migrationSkipsEncryptedKeys() {
        config.setAppPrivateKeyCipher(cipher.encrypt("MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC7"));
        config.setAlipayPublicKeyCipher("MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA");

        assertEquals(0, service.migratePlainKeys());
        verify(mapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("密钥列为空时迁移不做任何事")
    void migrationIgnoresEmptyColumns() {
        config.setAppPrivateKeyCipher(null);
        config.setAlipayPublicKeyCipher("");

        assertEquals(0, service.migratePlainKeys());
        verify(mapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("主密钥来自本地文件时不改写密钥列，但仍按明文兜底可用")
    void migrationSkippedWhenMasterKeyIsLocalFile(@TempDir Path tempDir) {
        PayProperties fileProperties = new PayProperties();
        fileProperties.setSecretKeyFile(tempDir.resolve("pay-master.key").toString());
        PayChannelConfigService fileService = new PayChannelConfigService(
                mapper, fileProperties, new PaySecretCipher(fileProperties));

        assertEquals(0, fileService.migratePlainKeys(), "本地文件主密钥不应改写库中密钥");
        verify(mapper, never()).update(any(), any());
        assertTrue(fileService.describe().getPrivateKeyConfigured(), "明文密钥仍应被视为已配置");
    }
}
