package com.csgo.trading.config.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * CSQAQ 第三方饰品价格 API 配置属性类。
 * 绑定 {@code csqaq} 前缀的配置项，提供 API Token、基础 URL、队列与漏桶限流参数。
 * 被 {@link com.csgo.trading.client.csqaq.CsqaqApiClient} 与 CSQAQ 异步队列组件注入使用。
 */
@Data
@Component
@ConfigurationProperties(prefix = "csqaq")
public class CsqaqProperties {
    /** CSQAQ 平台分配的 API 访问令牌，需在请求头 ApiToken 中携带 */
    private String apiToken;
    /** CSQAQ API 服务基础 URL，如 https://api.csqaq.com */
    private String baseUrl;

    /** CSQAQ 大盘子指数 ID。 */
    private Long broadIndexId = 1L;

    /** 需要同步的大盘 K 线周期。 */
    private java.util.List<String> broadKlinePeriods = java.util.List.of("1hour", "4hour", "1day", "7day");

    /** 外部请求超时时间（毫秒）。 */
    private int requestTimeoutMs = 10000;

    /** 每秒允许的出站请求次数（漏桶容量/补充速率），官方限制为同 IP 1 次/秒。 */
    private int rateLimitPerSecond = 1;

    /** Redis List 队列键名。 */
    private String queueKey = "csqaq:api:queue";

    /** 是否启动本机 CSQAQ 队列消费者。 */
    private boolean queueConsumerEnabled = true;

    /** 消费者 BRPOP 阻塞超时秒数。 */
    private int queueBrpopTimeoutSeconds = 5;

    /** 多实例消费锁 TTL 秒数。 */
    private int consumerLockTtlSeconds = 30;

    /** 同策略+同参数短窗口去重秒数，0 表示不去重。 */
    private int enqueueDedupSeconds = 10;
}
