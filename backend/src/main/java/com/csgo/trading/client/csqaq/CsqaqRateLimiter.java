package com.csgo.trading.client.csqaq;

import com.csgo.trading.config.properties.CsqaqProperties;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * CSQAQ 出站漏桶限流：基于 Bucket4j，默认 1 token/秒。
 * 仅由队列消费者在发起 HTTP 前调用 {@link #acquire()}。
 */
@Component
@RequiredArgsConstructor
public class CsqaqRateLimiter {

    private final CsqaqProperties properties;
    private Bucket bucket;

    @PostConstruct
    public void init() {
        int perSecond = Math.max(1, properties.getRateLimitPerSecond());
        Bandwidth limit = Bandwidth.simple(perSecond, Duration.ofSeconds(1));
        this.bucket = Bucket.builder().addLimit(limit).build();
    }

    /**
     * 阻塞直到获得 1 个令牌（保证全局出站不超过配置速率）。
     */
    public void acquire() {
        try {
            bucket.asBlocking().consume(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("CSQAQ 漏桶等待被中断", e);
        }
    }
}
