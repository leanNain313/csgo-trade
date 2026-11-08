package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 签发与校验配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {
    /** HMAC 签名密钥，长度需满足 jjwt 要求 */
    private String secret = "csgo-trading-system-secret-key-for-jwt-token-generation-2024";
    /** 令牌有效期（毫秒），默认 7 天 */
    private long expirationMs = 7L * 24 * 60 * 60 * 1000;
}
