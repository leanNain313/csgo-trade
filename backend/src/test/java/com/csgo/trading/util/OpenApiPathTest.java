package com.csgo.trading.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OpenApiPathTest {
    @Test
    void normalizeStripsQueryAndTrailingSlash() {
        assertEquals("", OpenApiPath.normalize(null));
        assertEquals("", OpenApiPath.normalize("  "));
        assertEquals("/api/open/docs", OpenApiPath.normalize("/api/open/docs"));
        assertEquals("/api/open/docs", OpenApiPath.normalize("/api/open/docs/"));
        assertEquals("/api/open/docs", OpenApiPath.normalize("/api/open/docs?current=1"));
        assertEquals("/api/open/item-kline", OpenApiPath.normalize("api/open/item-kline/"));
    }
}
