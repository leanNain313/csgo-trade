package com.csgo.trading.service.member.impl;

import com.csgo.trading.entity.member.MemberPlan;
import com.csgo.trading.entity.monitor.ItemMonitor;
import com.csgo.trading.mapper.monitor.ItemMonitorGroupMapper;
import com.csgo.trading.mapper.monitor.ItemMonitorMapper;
import com.csgo.trading.mapper.openapi.OpenApiTokenMapper;
import com.csgo.trading.service.member.MemberAiQuotaService;
import com.csgo.trading.service.member.MemberPlanService;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberQuotaServiceImplTest {

    @Mock
    private MemberPlanService memberPlanService;
    @Mock
    private MemberAiQuotaService memberAiQuotaService;
    @Mock
    private ItemMonitorGroupMapper itemMonitorGroupMapper;
    @Mock
    private ItemMonitorMapper itemMonitorMapper;
    @Mock
    private OpenApiTokenMapper openApiTokenMapper;

    @InjectMocks
    private MemberQuotaServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, ItemMonitor.class);
    }

    private MemberPlan plusPlan() {
        MemberPlan plan = new MemberPlan();
        plan.setLevel("PLUS");
        plan.setLevelName("进阶版");
        plan.setMonitorGroupLimit(10);
        plan.setMonitorItemLimit(200);
        plan.setOpenApiEnabled(1);
        plan.setOpenApiTokenLimit(3);
        plan.setOpenApiRateLimitPerMinute(120);
        return plan;
    }

    @Test
    void monitorItemQuotaRejectsExceededIncomingCount() {
        when(memberPlanService.effectivePlan(7L)).thenReturn(plusPlan());
        when(itemMonitorMapper.selectCount(any())).thenReturn(199L);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.assertMonitorItemQuota(7L, 2));
        assertTrue(ex.getMessage().contains("最多监控 200 件"));
    }

    @Test
    void unlimitedMonitorItemQuotaAllowsAnyIncomingCount() {
        MemberPlan plan = plusPlan();
        plan.setMonitorItemLimit(-1);
        when(memberPlanService.effectivePlan(7L)).thenReturn(plan);

        assertDoesNotThrow(() -> service.assertMonitorItemQuota(7L, 10000));
    }

    @Test
    void apiRateLimitUsesTheSmallerPositiveLimit() {
        when(memberPlanService.effectivePlan(7L)).thenReturn(plusPlan());

        assertEquals(80, service.effectiveApiRateLimit(7L, 80));
        assertEquals(120, service.effectiveApiRateLimit(7L, 600));
    }

    @Test
    void unlimitedPlanRateFollowsEndpointLimit() {
        MemberPlan plan = plusPlan();
        plan.setOpenApiRateLimitPerMinute(-1);
        when(memberPlanService.effectivePlan(7L)).thenReturn(plan);

        assertEquals(60, service.effectiveApiRateLimit(7L, 60));
    }

    @Test
    void freeLevelRejectsOpenApi() {
        MemberPlan plan = plusPlan();
        plan.setLevelName("免费版");
        plan.setOpenApiEnabled(0);
        when(memberPlanService.effectivePlan(7L)).thenReturn(plan);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> service.effectiveApiRateLimit(7L, 60));
        assertEquals("当前会员等级不支持开放接口", ex.getMessage());
    }
}
