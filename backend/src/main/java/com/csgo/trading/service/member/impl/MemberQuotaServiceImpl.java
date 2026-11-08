package com.csgo.trading.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.entity.member.MemberPlan;
import com.csgo.trading.entity.monitor.ItemMonitor;
import com.csgo.trading.entity.monitor.ItemMonitorGroup;
import com.csgo.trading.entity.openapi.OpenApiToken;
import com.csgo.trading.mapper.monitor.ItemMonitorGroupMapper;
import com.csgo.trading.mapper.monitor.ItemMonitorMapper;
import com.csgo.trading.mapper.openapi.OpenApiTokenMapper;
import com.csgo.trading.service.member.MemberAiQuotaService;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.member.MemberQuotaService;
import com.csgo.trading.vo.member.MemberUsageVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 会员额度实现。
 * <p>
 * 用量按用户实时统计（分组数、监控饰品总数、令牌数、本月 AI 次数）。
 * 实时统计保证额度不会被历史数据或缓存误导，代价是每次写入前多几条 count 查询。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class MemberQuotaServiceImpl implements MemberQuotaService {

    private final MemberPlanService memberPlanService;
    private final MemberAiQuotaService memberAiQuotaService;
    private final ItemMonitorGroupMapper itemMonitorGroupMapper;
    private final ItemMonitorMapper itemMonitorMapper;
    private final OpenApiTokenMapper openApiTokenMapper;

    @Override
    public MemberUsageVO usage(Long userId, MemberPlan plan) {
        MemberUsageVO usage = new MemberUsageVO();
        usage.setMonitorGroupUsed(countGroups(userId));
        usage.setMonitorGroupLimit(plan.getMonitorGroupLimit());
        usage.setMonitorItemUsed(countItems(userId));
        usage.setMonitorItemLimit(plan.getMonitorItemLimit());
        usage.setOpenApiEnabled(plan.getOpenApiEnabled());
        usage.setOpenApiTokenUsed(countTokens(userId));
        usage.setOpenApiTokenLimit(plan.getOpenApiTokenLimit());
        usage.setAiUsed(memberAiQuotaService.usedThisMonth(userId));
        usage.setAiMonthlyLimit(plan.getAiMonthlyLimit());
        return usage;
    }

    @Override
    public void assertMonitorGroupQuota(Long userId) {
        MemberPlan plan = memberPlanService.effectivePlan(userId);
        int limit = plan.getMonitorGroupLimit() == null ? MemberPlan.UNLIMITED : plan.getMonitorGroupLimit();
        if (limit == MemberPlan.UNLIMITED) {
            return;
        }
        long used = countGroups(userId);
        if (used >= limit) {
            throw new RuntimeException(String.format("%s最多创建 %d 个监控分组，升级会员可扩容",
                    plan.getLevelName(), limit));
        }
    }

    @Override
    public void assertMonitorItemQuota(Long userId, int incoming) {
        MemberPlan plan = memberPlanService.effectivePlan(userId);
        int limit = plan.getMonitorItemLimit() == null ? MemberPlan.UNLIMITED : plan.getMonitorItemLimit();
        if (limit == MemberPlan.UNLIMITED) {
            return;
        }
        long used = countItems(userId);
        if (used + Math.max(incoming, 0) > limit) {
            throw new RuntimeException(String.format("%s最多监控 %d 件饰品（当前 %d 件），升级会员可扩容",
                    plan.getLevelName(), limit, used));
        }
    }

    @Override
    public void assertOpenApiAvailable(Long userId) {
        MemberPlan plan = memberPlanService.effectivePlan(userId);
        if (plan.getOpenApiEnabled() == null || plan.getOpenApiEnabled() != 1) {
            throw new RuntimeException(String.format("%s暂不支持开放接口，升级 PLUS 及以上会员可用", plan.getLevelName()));
        }
    }

    @Override
    public void assertApiTokenQuota(Long userId, long currentTokenCount) {
        MemberPlan plan = memberPlanService.effectivePlan(userId);
        int limit = plan.getOpenApiTokenLimit() == null ? 0 : plan.getOpenApiTokenLimit();
        if (limit == MemberPlan.UNLIMITED) {
            return;
        }
        if (currentTokenCount >= limit) {
            throw new RuntimeException(String.format("%s最多创建 %d 个开放平台令牌，升级会员可扩容",
                    plan.getLevelName(), limit));
        }
    }

    @Override
    public int effectiveApiRateLimit(Long userId, int endpointLimit) {
        MemberPlan plan = memberPlanService.effectivePlan(userId);
        int planLimit = plan.getOpenApiRateLimitPerMinute() == null
                ? MemberPlan.UNLIMITED : plan.getOpenApiRateLimitPerMinute();
        if (plan.getOpenApiEnabled() == null || plan.getOpenApiEnabled() != 1) {
            throw new RuntimeException("当前会员等级不支持开放接口");
        }
        if (planLimit == MemberPlan.UNLIMITED) {
            return endpointLimit;
        }
        if (endpointLimit <= 0) {
            return planLimit;
        }
        return Math.min(planLimit, endpointLimit);
    }

    private long countGroups(Long userId) {
        Long count = itemMonitorGroupMapper.selectCount(new LambdaQueryWrapper<ItemMonitorGroup>()
                .eq(ItemMonitorGroup::getUserId, userId));
        return count == null ? 0L : count;
    }

    private long countItems(Long userId) {
        Long count = itemMonitorMapper.selectCount(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getUserId, userId));
        return count == null ? 0L : count;
    }

    private long countTokens(Long userId) {
        if (userId == null) {
            return 0L;
        }
        Long count = openApiTokenMapper.selectCount(new LambdaQueryWrapper<OpenApiToken>()
                .eq(OpenApiToken::getUserId, userId));
        return count == null ? 0L : count;
    }
}
