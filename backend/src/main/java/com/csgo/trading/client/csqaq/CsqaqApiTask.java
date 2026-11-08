package com.csgo.trading.client.csqaq;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * CSQAQ Redis 队列任务消息体。
 * 生产者序列化后 LPUSH；消费者 BRPOP 反序列化后按 strategyType 分发策略。
 */
@Data
public class CsqaqApiTask {
    /** 请求追踪 ID */
    private String requestId;
    /** {@link com.csgo.trading.enums.CsqaqApiStrategyEnum} 枚举名 */
    private String strategyType;
    /** 策略 execute 入参 */
    private Map<String, Object> params = new HashMap<>();
    /** 入队时间戳毫秒 */
    private long createdAt;
    /** 任务中心记录ID，消费者回写状态用 */
    private Long taskRecordId;
    /** 为 true 时消费者把 SUCCESS/FAIL 写入 Redis，供调用方等待执行结束 */
    private boolean awaitResult;
}
