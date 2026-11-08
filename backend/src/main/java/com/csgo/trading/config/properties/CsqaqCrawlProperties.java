package com.csgo.trading.config.properties;

import com.csgo.trading.util.ApiRouteUtil;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 本地 CSQAQ 爬取服务配置，绑定 {@code csqaq-crawl}。
 * 健康检查、全量 K 线、差量 K 线的路径写在 {@code routes}，代码不写死路由。
 */
@Data
@Component
@ConfigurationProperties(prefix = "csqaq-crawl")
public class CsqaqCrawlProperties {

    /** 爬取服务根地址，默认本机 8091。 */
    private String baseUrl = "http://127.0.0.1:8091";
    /** 爬取请求超时，毫秒。全量 K 线可能较慢，默认两分钟。 */
    private int requestTimeoutMs = 120000;
    /** 出站间隔秒数，默认每 2 秒 1 次。 */
    private int rateLimitIntervalSeconds = 2;
    /** Redis List 队列键。 */
    private String queueKey = "csqaq:crawl:queue";
    /** 是否启动本机爬取队列消费者。 */
    private boolean queueConsumerEnabled = true;
    /** BRPOP 阻塞超时秒数。 */
    private int queueBrpopTimeoutSeconds = 5;
    /** 多实例消费锁 TTL 秒数。 */
    private int consumerLockTtlSeconds = 30;
    /** 入队去重秒数，0 表示不去重。 */
    private int enqueueDedupSeconds = 10;
    /** 全量 K 线请求爬取服务的最大翻页，与爬取服务 {@code maxPages} 默认一致。 */
    private int klineMaxPages = 74;
    /** 爬取服务路由，对应 YAML {@code csqaq-crawl.routes}。 */
    private Routes routes = new Routes();

    /**
     * 健康检查完整地址。
     * @return baseUrl + routes.health
     */
    public String healthUrl() {
        return ApiRouteUtil.join(baseUrl, routes.getHealth(), null);
    }

    /**
     * 全量 K 线完整地址，不含查询参数。
     * @return baseUrl + routes.kline
     */
    public String klineUrl() {
        return ApiRouteUtil.join(baseUrl, routes.getKline(), null);
    }

    /**
     * 差量 K 线完整地址，不含查询参数。
     * @return baseUrl + routes.klineDelta
     */
    public String klineDeltaUrl() {
        return ApiRouteUtil.join(baseUrl, routes.getKlineDelta(), null);
    }

    /**
     * 爬取服务路径配置。字段名与 YAML 中划线转驼峰后的键对应。
     */
    @Data
    public static class Routes {
        /** 健康检查路径。 */
        private String health = "/health";
        /** 全量 K 线路径。 */
        private String kline = "/api/csqaq/kline";
        /** 差量 K 线路径。 */
        private String klineDelta = "/api/csqaq/kline/delta";
    }
}
