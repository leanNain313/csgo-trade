package com.csgo.trading.service.user.impl;

import com.csgo.trading.config.properties.EmailProperties;
import com.csgo.trading.service.user.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Collection;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link VerificationCodeServiceImpl} 的发送链路测试。
 * <p>
 * 用 Mock 的 Redis 与邮件服务校验：验证码 TTL 取自 {@code email.code-expire-minutes}，
 * 邮件投递失败时回滚验证码与冷却键，避免用户被 60 秒冷却卡住。
 * </p>
 */
class VerificationCodeServiceImplTest {

    private StringRedisTemplate redisTemplate;
    private ValueOperations<String, String> valueOperations;
    private EmailService emailService;
    private VerificationCodeServiceImpl service;

    /**
     * 准备 Redis 与邮件服务的替身，并放开重发与日限额校验。
     */
    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        redisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(redisTemplate.hasKey(anyString())).thenReturn(false);
        when(valueOperations.increment(anyString())).thenReturn(1L);

        EmailProperties properties = new EmailProperties();
        properties.setCodeExpireMinutes(5);

        emailService = mock(EmailService.class);
        service = new VerificationCodeServiceImpl(redisTemplate, emailService, properties);
    }

    @Test
    @DisplayName("验证码 TTL 与邮件展示有效期统一取配置值")
    void codeTtlFollowsConfiguredExpireMinutes() {
        service.sendCode("user@example.com", "REGISTER", "1.1.1.1");

        verify(valueOperations).set(eq("email:code:REGISTER:user@example.com"), anyString(), eq(5L), eq(TimeUnit.MINUTES));
        verify(valueOperations).set(eq("email:resend:REGISTER:user@example.com"), eq("1"), eq(60L), eq(TimeUnit.SECONDS));
        verify(emailService).sendVerificationCode(eq("user@example.com"), anyString(), eq("REGISTER"));
    }

    @Test
    @DisplayName("邮件发送失败时回滚验证码与冷却键并抛出原异常")
    void mailFailureRollsBackCodeAndCooldown() {
        doThrow(new RuntimeException("验证码邮件发送失败，请稍后重试"))
                .when(emailService).sendVerificationCode(anyString(), anyString(), anyString());

        RuntimeException error = assertThrows(RuntimeException.class,
                () -> service.sendCode("user@example.com", "REGISTER", "1.1.1.1"));

        assertEquals("验证码邮件发送失败，请稍后重试", error.getMessage());
        verify(redisTemplate).delete(argThat((Collection<String> keys) ->
                keys.size() == 2
                        && keys.contains("email:code:REGISTER:user@example.com")
                        && keys.contains("email:resend:REGISTER:user@example.com")));
    }
}
