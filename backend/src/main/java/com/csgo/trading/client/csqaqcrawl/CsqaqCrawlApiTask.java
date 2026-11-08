package com.csgo.trading.client.csqaqcrawl;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * 爬取服务 Redis 队列消息。
 * 生产者 LPUSH JSON，消费者 BRPOP 后按 strategyType 分发。
 */
@Data
public class CsqaqCrawlApiTask {
    /** 请求追踪 ID */
    private String requestId;
    /** {@link com.csgo.trading.enums.CsqaqCrawlStrategyEnum} 枚举名 */
    private String strategyType;
    /** 策略入参 */
    private Map<String, Object> params = new HashMap<>();
    /** 入队时间戳毫秒 */
    private long createdAt;
    /** 任务中心主键，消费者回写状态 */
    private Long taskRecordId;
}
