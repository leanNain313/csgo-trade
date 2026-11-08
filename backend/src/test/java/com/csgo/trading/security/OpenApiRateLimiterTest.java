package com.csgo.trading.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenApiRateLimiterTest {
    @Test
    void bucketsAreIndependentPerTokenAndPath() {
        OpenApiRateLimiter limiter = new OpenApiRateLimiter();
        assertTrue(limiter.tryConsume(1L, "/api/open/docs", 1));
        assertFalse(limiter.tryConsume(1L, "/api/open/docs", 1));
        assertTrue(limiter.tryConsume(1L, "/api/open/item-kline", 1));
        assertTrue(limiter.tryConsume(2L, "/api/open/docs", 1));
    }

    @Test
    void changedPermitRebuildsBucket() {
        OpenApiRateLimiter limiter = new OpenApiRateLimiter();
        assertTrue(limiter.tryConsume(1L, "/api/open/docs", 1));
        assertFalse(limiter.tryConsume(1L, "/api/open/docs", 1));
        assertTrue(limiter.tryConsume(1L, "/api/open/docs", 2));
    }

    @Test
    void rejectsMissingTokenOrPath() {
        OpenApiRateLimiter limiter = new OpenApiRateLimiter();
        assertFalse(limiter.tryConsume(null, "/api/open/docs", 10));
        assertFalse(limiter.tryConsume(1L, " ", 10));
    }
}
