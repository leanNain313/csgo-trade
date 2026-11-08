package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * SteamDT 开放平台配置。
 * <p>
 * 大盘最新指数走 {@code https://open.steamdt.com}，请求头 {@code Authorization: Bearer {API_KEY}}。
 * Key 与网页端 access-token 不是同一套凭证，只从环境变量读取。
 * </p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "steamdt-open")
public class SteamDtOpenProperties {
    /** 关闭后指数同步与探活直接失败。 */
    private boolean enabled = true;
    /** 开放平台根地址，不含路径。 */
    private String baseUrl = "https://open.steamdt.com";
    /** 大盘最新指数路径。 */
    private String indexPath = "/open/cs2/broad/v1/index";
    /** 个人中心申请的 API Key，对应环境变量 STEAMDT_API_KEY。 */
    private String apiKey = "";
    /** User-Agent。 */
    private String userAgent = "csgo-item-trading/1.0";
}
