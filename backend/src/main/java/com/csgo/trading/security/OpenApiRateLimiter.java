package com.csgo.trading.security;

import cn.hutool.core.util.StrUtil;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 开放平台入站令牌桶。
 * <p>
 * 每个访问令牌、每个接口路径单独一个桶。容量和补充速率都来自该接口的每分钟额度。
 * 额度变化时为这个键重建桶，下一笔调用即按新规则计数。
 * 使用 Bucket4j {@code refillGreedy}，令牌按分钟平滑补回，而不是固定窗口整段重置。
 * 桶放在当前进程内存里，多实例时每个进程各自计数。
 * </p>
 */
@Component
public class OpenApiRateLimiter {
    private final ConcurrentHashMap<String, BucketState> buckets = new ConcurrentHashMap<>();

    /**
     * 为指定令牌和接口消耗 1 个桶令牌。
     * @param tokenId 开放平台令牌 ID
     * @param path 开放接口唯一路径
     * @param permitsPerMinute 该接口每个令牌每分钟可调用次数
     * @return 拿到令牌返回 true；桶空返回 false，调用方应响应 429
     */
    public boolean tryConsume(Long tokenId, String path, int permitsPerMinute) {
        if (tokenId == null || StrUtil.isBlank(path)) {
            return false;
        }
        int permits = Math.max(1, permitsPerMinute);
        String key = tokenId + " " + path;
        BucketState state = buckets.compute(key, (ignored, old) -> {
            if (old != null && old.permits == permits) {
                return old;
            }
            return new BucketState(permits, createBucket(permits));
        });
        return state.bucket.tryConsume(1);
    }

    /**
     * 按给定额度建一个贪心补充的令牌桶。
     * @param permits 每分钟可消耗次数，同时作为桶容量
     * @return 新桶
     */
    private static Bucket createBucket(int permits) {
        Bandwidth limit = Bandwidth.builder()
                .capacity(permits)
                .refillGreedy(permits, Duration.ofMinutes(1))
                .build();
        return Bucket.builder().addLimit(limit).build();
    }

    /**
     * 某个令牌在某个接口上的桶，以及建桶时的额度。额度变了就换新桶。
     */
    private static final class BucketState {
        private final int permits;
        private final Bucket bucket;

        private BucketState(int permits, Bucket bucket) {
            this.permits = permits;
            this.bucket = bucket;
        }
    }
}
