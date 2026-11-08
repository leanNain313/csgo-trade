package com.csgo.trading.service.payment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

/**
 * 支付相关的 Redis 分布式锁。
 * <p>
 * 加锁用 {@code SET NX PX}，释放用 Lua 比较持有者后再删除，避免锁超时后误删他人的锁。
 * 对账任务与退款任务执行都靠它避免多实例或重复触发时并行跑同一批数据；
 * 真正的幂等仍由数据库条件更新兜底。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayLockService {
    private static final String LOCK_PREFIX = "pay:lock:";
    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('GET', KEYS[1]) == ARGV[1] then return redis.call('DEL', KEYS[1]) else return 0 end",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    /**
     * 尝试获取锁。
     * @param name 锁名
     * @param ttl 锁有效期
     * @return 持有者令牌，获取失败返回 null
     */
    public String tryLock(String name, Duration ttl) {
        String token = UUID.randomUUID().toString();
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(LOCK_PREFIX + name, token, ttl);
        return Boolean.TRUE.equals(acquired) ? token : null;
    }

    /**
     * 释放自己持有的锁，令牌不匹配时不做任何操作。
     * @param name 锁名
     * @param token {@link #tryLock} 返回的令牌
     */
    public void unlock(String name, String token) {
        if (token == null) {
            return;
        }
        try {
            redisTemplate.execute(RELEASE_SCRIPT, List.of(LOCK_PREFIX + name), token);
        } catch (RuntimeException e) {
            log.warn("释放支付锁失败 name={}: {}", name, e.getMessage());
        }
    }
}
