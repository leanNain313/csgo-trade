package com.csgo.trading.service.payment;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 生成全局唯一商户订单号：自然日 yyyyMMdd 前缀加五位 Redis 当日序号。
 * <p>
 * Lua 在 Redis 内原子地执行 INCR、超限检查和设置过期时间，避免多个应用实例之间
 * 的并发竞争及在达到五位数上限时继续消耗序号。超过上限时拒绝创建订单，不截断序号。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class PayOrderNumberService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;
    private static final String KEY_PREFIX = "pay:order:sequence:";
    private static final DefaultRedisScript<Long> NEXT_SEQUENCE_SCRIPT = new DefaultRedisScript<>(
            "local current = tonumber(redis.call('GET', KEYS[1]) or '0') "
                    + "if current >= 99999 then return -1 end "
                    + "local next = redis.call('INCR', KEYS[1]) "
                    + "if next == 1 then redis.call('EXPIRE', KEYS[1], tonumber(ARGV[1])) end "
                    + "return next",
            Long.class);

    private final StringRedisTemplate redisTemplate;

    /**
     * 原子取得当日序号并拼接订单号。
     * @return 19 位商户订单号
     * @throws IllegalStateException 当日序号超过 99999，或 Redis 不可用时
     */
    public String nextOrderNo() {
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        String date = today.format(DATE_FORMAT);
        String key = KEY_PREFIX + date;
        long ttlSeconds = java.time.Duration.between(
                ZonedDateTime.now(BUSINESS_ZONE), today.plusDays(2).atStartOfDay(BUSINESS_ZONE)).getSeconds();
        Long sequence = redisTemplate.execute(NEXT_SEQUENCE_SCRIPT, List.of(key), Long.toString(ttlSeconds));
        if (sequence == null) {
            throw new IllegalStateException("订单号生成失败：Redis 未返回序号");
        }
        if (sequence < 0 || sequence > 99999) {
            throw new IllegalStateException("今日支付订单号已达上限，请稍后重试并联系管理员");
        }
        return date + String.format("%05d", sequence);
    }
}
