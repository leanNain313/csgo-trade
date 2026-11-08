package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * IP 归属地查询外部服务配置属性类。
 * 绑定 {@code ip-location} 前缀的配置项，支持太平洋在线（pconline）与 ip-api 两个数据源。
 * 各数据源可独立开关、配置基础 URL、超时时间及 User-Agent 等 HTTP 参数。
 */
@Data
@Component
@ConfigurationProperties(prefix = "ip-location")
public class IpLocationProperties {

    /** 太平洋在线 whois 接口配置 */
    private Pconline pconline = new Pconline();
    /** ip-api.com 备用接口配置 */
    private IpApi ipApi = new IpApi();
    /**
     * 太平洋在线 IP 归属地查询接口配置。
     * 默认启用，基础 URL 指向 whois.pconline.com.cn，适用于国内 IP 解析。
     */
    @Data
    public static class Pconline {
        /** 是否启用该数据源 */
        private boolean enabled = true;
        /** API 基础 URL */
        private String baseUrl = "https://whois.pconline.com.cn";
        /** HTTP 请求超时时间（毫秒） */
        private int timeoutMs = 5000;
        /** 请求 User-Agent 标识 */
        private String userAgent = "csgo-item-trading/1.0";
    }
    /**
     * ip-api.com 备用 IP 归属地查询接口配置。
     * 默认启用，适用于 pconline 不可用时的降级查询。
     */
    @Data
    public static class IpApi {
        /** 是否启用该数据源 */
        private boolean enabled = true;
        /** API 基础 URL */
        private String baseUrl = "http://ip-api.com";
        /** HTTP 请求超时时间（毫秒） */
        private int timeoutMs = 5000;
    }
}
