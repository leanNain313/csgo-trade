package com.csgo.trading.client.csqaqcrawl;

import com.csgo.trading.config.properties.CsqaqCrawlProperties;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 爬取服务出站漏桶。默认每 2 秒放行 1 次，只在队列消费者发 HTTP 前调用。
 */
@Component
@RequiredArgsConstructor
public class CsqaqCrawlRateLimiter {

    private final CsqaqCrawlProperties properties;
    private Bucket bucket;

    /**
     * 按配置间隔建桶。间隔至少 1 秒。
     */
    @PostConstruct
    public void init() {
        int seconds = Math.max(1, properties.getRateLimitIntervalSeconds());
        Bandwidth limit = Bandwidth.simple(1, Duration.ofSeconds(seconds));
        this.bucket = Bucket.builder().addLimit(limit).build();
    }

    /**
     * 阻塞直到取得 1 个令牌。
     */
    public void acquire() {
        try {
            bucket.asBlocking().consume(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("爬取服务漏桶等待被中断", e);
        }
    }
}
