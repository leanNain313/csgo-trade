package com.csgo.trading.client.csqaq;

/**
 * CSQAQ API 请求频率超限异常。
 * 当调用饰品图片等接口收到 HTTP 429 Too Many Requests 响应时抛出。
 * 携带触发限流的 goodId，供上层缓存 miss 标记或延迟重试策略使用。
 */
public class CsqaqRateLimitException extends RuntimeException {

    private final Integer goodId;

    /**
     * 构造 CSQAQ 限流异常，记录触发限流的饰品 ID。
     * 异常 message 包含 goodId 便于日志排查与监控告警。
     * @param goodId 请求限流时正在查询的 CSQAQ 饰品 ID
     */
    public CsqaqRateLimitException(Integer goodId) {
        super("CSQAQ rate limited for goodId=" + goodId);
        this.goodId = goodId;
    }

    /**
     * 获取触发限流的 CSQAQ 饰品 ID。
     * 上层可据此写入 Redis 限流标记，避免短时间内重复请求同一饰品图片。
     * @return 被限流请求的 goodId
     */
    public Integer getGoodId() {
        return goodId;
    }
}
