package com.csgo.trading.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.*;

class IpUtilsTest {

    @Test
    void isValidIp_acceptsIpv4() {
        assertTrue(IpUtils.isValidIp("183.251.237.253"));
        assertTrue(IpUtils.isValidIp("8.8.8.8"));
    }

    @Test
    void isValidIp_rejectsInvalid() {
        assertFalse(IpUtils.isValidIp(""));
        assertFalse(IpUtils.isValidIp("unknown"));
        assertFalse(IpUtils.isValidIp("999.1.1.1"));
    }

    @Test
    void isInternalIp_detectsPrivateAndLoopback() {
        assertTrue(IpUtils.isInternalIp("127.0.0.1"));
        assertTrue(IpUtils.isInternalIp("192.168.1.100"));
        assertTrue(IpUtils.isInternalIp("10.0.0.1"));
        assertTrue(IpUtils.isInternalIp("172.16.0.1"));
        assertFalse(IpUtils.isInternalIp("183.251.237.253"));
        assertFalse(IpUtils.isInternalIp("8.8.8.8"));
    }

    @Test
    void getClientIp_prefersXClientIp() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Client-Ip", "183.251.237.253");
        request.addHeader("X-Real-IP", "1.1.1.1");

        assertEquals("183.251.237.253", IpUtils.getClientIp(request));
    }

    @Test
    void getClientIp_usesXForwardedForBeforeRealIp() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "183.251.237.253, 10.0.0.1");
        request.addHeader("X-Real-IP", "1.1.1.1");

        assertEquals("183.251.237.253", IpUtils.getClientIp(request));
    }

    @Test
    void getClientIp_skipsLoopbackInForwardedFor() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "127.0.0.1, 183.251.237.253");

        assertEquals("183.251.237.253", IpUtils.getClientIp(request));
    }

    @Test
    void normalizeIp_convertsIpv6Loopback() {
        assertEquals("127.0.0.1", IpUtils.normalizeIp("::1"));
    }
}
