package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * SteamDT 网页端接口配置。
 * <p>
 * 统计摘要与大盘 K 线共用根地址。K 线接口需要登录态请求头，token 与设备号只从配置读取，不写死在代码里。
 * </p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "steamdt-web")
public class SteamDtWebProperties {
    /** 是否允许请求 SteamDT。关闭后摘要与 K 线都会直接失败。 */
    private boolean enabled = true;
    /** 站点根地址，不含路径。 */
    private String baseUrl = "https://www.steamdt.com";
    /** 大盘统计摘要路径。 */
    private String summaryPath = "/api/index/statistics/v1/summary";
    /** 大盘 K 线路径。单次最多返回约 70 根。 */
    private String klinePath = "/api/user/item/block/v1/kline";
    /** 请求头 access-token。会话会过期，通过环境变量替换。 */
    private String accessToken = "";
    /** 请求头 x-device-id，与抓包设备保持一致。 */
    private String deviceId = "";
    /** 请求头 language。 */
    private String language = "zh_CN";
    /** 请求头 x-currency。 */
    private String currency = "CNY";
    /** 请求头 x-app-version。 */
    private String appVersion = "1.0.0";
    /** 请求头 x-device，网页端为 1。 */
    private String device = "1";
    /** 请求头 Origin。 */
    private String origin = "https://www.steamdt.com";
    /** 请求头 Referer。 */
    private String referer = "https://www.steamdt.com/section?type=BROAD";
    /** 单页条数上限，满页才继续向过去翻。 */
    private int klinePageSize = 70;
    /** 翻页间隔毫秒，避免连续打满接口。 */
    private int klinePageIntervalMs = 300;
    /** 单次同步最多翻页数。时 K 全历史到此为止。 */
    private int klineMaxPages = 400;
    /** 预留的请求超时配置，当前与全局 RestTemplate 超时共用。 */
    private int requestTimeoutMs = 10000;
    /** User-Agent。 */
    private String userAgent = "csgo-item-trading/1.0";
}
