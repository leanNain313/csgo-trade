package com.csgo.trading.service.user.impl;

import cn.hutool.core.util.RandomUtil;
import com.csgo.trading.config.properties.EmailProperties;
import com.csgo.trading.service.user.EmailService;
import com.csgo.trading.service.user.VerificationCodeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 邮箱验证码服务实现，为注册与密码重置提供 Redis 驱动的验证码存取与限流。
 * Redis 键：email:code:{type}:{email}（验证码）、email:resend:{type}:{email}（60s 冷却）、email:daily:{ip}（日限额）。
 * 验证码 TTL 与邮件里展示的有效期统一取自 {@code email.code-expire-minutes}。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VerificationCodeServiceImpl implements VerificationCodeService {

    private final StringRedisTemplate redisTemplate;
    private final EmailService emailService;
    private final EmailProperties emailProperties;

    private static final long RESEND_INTERVAL_SECONDS = 60;

    /**
     * 生成 6 位验证码写入 Redis 并发送邮件，受重发间隔与 IP 日限额约束。
     * 首次 increment 日计数键时设置 1 天过期；验证码 TTL 由 {@code email.code-expire-minutes} 决定，重发冷却 60 秒。
     * 邮件投递失败会立刻清掉验证码与冷却键，用户无需等待 60 秒即可重试。
     * @param email 收件邮箱
     * @param type REGISTER 或 RESET_PASSWORD
     * @param clientIp 客户端 IP，用于 email:daily:{ip} 计数
     * @throws RuntimeException 60 秒内重复发送；当日该 IP 发送超过 10 次；邮件投递失败
     */
    @Override
    public void sendCode(String email, String type, String clientIp) {
        String resendKey = "email:resend:" + type + ":" + email;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(resendKey))) {
            throw new RuntimeException("发送过于频繁，请60秒后再试");
        }
        String dailyKey = "email:daily:" + clientIp;
        Long count = redisTemplate.opsForValue().increment(dailyKey);
        if (count != null && count == 1) {
            redisTemplate.expire(dailyKey, 1, TimeUnit.DAYS);
        }
        if (count != null && count > 10) {
            throw new RuntimeException("今日发送次数已达上限");
        }

        long codeTtlMinutes = Math.max(1, emailProperties.getCodeExpireMinutes());
        String code = RandomUtil.randomNumbers(6);
        String codeKey = codeKey(email, type);
        redisTemplate.opsForValue().set(codeKey, code, codeTtlMinutes, TimeUnit.MINUTES);
        redisTemplate.opsForValue().set(resendKey, "1", RESEND_INTERVAL_SECONDS, TimeUnit.SECONDS);

        try {
            emailService.sendVerificationCode(email, code, type);
        } catch (RuntimeException e) {
            redisTemplate.delete(List.of(codeKey, resendKey));
            log.warn("验证码邮件发送失败，已回滚验证码 type={} reason={}", type, e.getMessage());
            throw e;
        }
    }

    /**
     * 比对 Redis 中存储的验证码，匹配成功后删除键以防重复使用。
     * @param email 邮箱
     * @param type 业务类型
     * @param code 用户输入的验证码
     * @return 校验是否通过
     */
    @Override
    public boolean verify(String email, String type, String code) {
        String stored = redisTemplate.opsForValue().get(codeKey(email, type));
        if (stored != null && stored.equals(code)) {
            redisTemplate.delete(codeKey(email, type));
            return true;
        }
        return false;
    }

    /**
     * 构造验证码 Redis 键名。
     * @param email 邮箱
     * @param type 业务类型
     * @return 键名 email:code:{type}:{email}
     */
    private String codeKey(String email, String type) {
        return "email:code:" + type + ":" + email;
    }
}
