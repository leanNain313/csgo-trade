package com.csgo.trading.service.system.impl;

import com.csgo.trading.config.properties.IpLocationProperties;
import com.csgo.trading.vo.system.IpLocationVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.*;

class IpLocationServiceImplTest {

    private IpLocationServiceImpl service;

    @BeforeEach
    void setUp() {
        IpLocationProperties properties = new IpLocationProperties();
        service = new IpLocationServiceImpl(properties);
    }

    @Test
    void lookup_internalIp_returnsInternalLocation() {
        IpLocationVO result = service.lookup("127.0.0.1");
        assertEquals("内网地址", result.getLocation());
    }

    @Test
    void lookup_privateIp_returnsInternalLocation() {
        IpLocationVO result = service.lookup("192.168.1.100");
        assertEquals("内网地址", result.getLocation());
    }

    @Test
    void lookup_invalidIp_returnsUnknownLocation() {
        IpLocationVO result = service.lookup("not-an-ip");
        assertEquals("未知归属地", result.getLocation());
    }

    @Test
    void lookup_cachesSuccessfulResult() {
        IpLocationVO first = service.lookup("127.0.0.1");
        IpLocationVO second = service.lookup("127.0.0.1");
        assertEquals(first.getLocation(), second.getLocation());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "IP_LOCATION_INTEGRATION", matches = "true")
    void lookup_mobileIp_prefersPconlineForFujianNingde() {
        IpLocationVO result = service.lookup("183.251.237.253");

        assertEquals("183.251.237.253", result.getIp());
        assertTrue(result.getLocation().contains("福建") || result.getLocation().contains("宁德"),
                "expected Fujian/Ningde but got: " + result.getLocation());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "IP_LOCATION_INTEGRATION", matches = "true")
    void lookup_publicDnsIp_returnsUnitedStates() {
        IpLocationVO result = service.lookup("8.8.8.8");

        assertNotEquals("未知归属地", result.getLocation());
        assertTrue(result.getLocation().contains("美国") || result.getLocation().contains("Google"),
                "expected US location but got: " + result.getLocation());
    }
}
