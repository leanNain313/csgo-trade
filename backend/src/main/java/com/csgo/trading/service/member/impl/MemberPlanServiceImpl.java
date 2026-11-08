package com.csgo.trading.service.member.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.dto.member.MemberPlanUpdateDTO;
import com.csgo.trading.entity.member.MemberPlan;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.enums.MemberLevel;
import com.csgo.trading.mapper.member.MemberPlanMapper;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.vo.member.MemberPlanVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * 会员权益档位实现。
 * <p>
 * 档位列表缓存在 Redis，后台修改额度后立即失效。用户当前生效档位按
 * {@code user.member_level} 与 {@code member_expire_time} 判定：到期后自动回落 FREE 并回写，
 * 因此无需额外的定时任务清理过期会员。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberPlanServiceImpl implements MemberPlanService {

    private static final long PLAN_CACHE_HOURS = 6L;

    private final MemberPlanMapper memberPlanMapper;
    private final UserMapper userMapper;
    private final RedisCacheService cacheService;

    @Override
    public List<MemberPlanVO> listAll() {
        return loadPlans();
    }

    @Override
    public List<MemberPlanVO> listEnabled() {
        List<MemberPlanVO> enabled = new ArrayList<>();
        for (MemberPlanVO plan : loadPlans()) {
            if (plan.getStatus() == null || plan.getStatus() == 1) {
                enabled.add(plan);
            }
        }
        return enabled;
    }

    @Override
    public MemberPlan planByLevel(String level) {
        MemberLevel target = MemberLevel.fromName(level);
        List<MemberPlanVO> plans = loadPlans();
        for (MemberPlanVO plan : plans) {
            if (target.name().equals(plan.getLevel())) {
                return BeanUtil.copyProperties(plan, MemberPlan.class);
            }
        }
        return fallbackPlan(target);
    }

    @Override
    public MemberPlan effectivePlan(Long userId) {
        return planByLevel(effectiveLevel(userId));
    }

    @Override
    public String effectiveLevel(Long userId) {
        if (userId == null) {
            return MemberLevel.FREE.name();
        }
        User user;
        try {
            user = userMapper.selectById(userId);
        } catch (Exception e) {
            // user 表尚未加会员字段时不影响登录，按免费版处理
            log.warn("读取会员等级失败，按免费版处理 userId={}: {}", userId, e.getMessage());
            return MemberLevel.FREE.name();
        }
        if (user == null) {
            return MemberLevel.FREE.name();
        }
        LocalDateTime expireTime = user.getMemberExpireTime();
        String level = user.getMemberLevel();
        if (expireTime != null && expireTime.isBefore(LocalDateTime.now())) {
            try {
                User patch = new User();
                patch.setId(userId);
                patch.setMemberLevel(MemberLevel.FREE.name());
                userMapper.updateById(patch);
                userMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<User>()
                        .eq(User::getId, userId)
                        .set(User::getMemberExpireTime, null));
            } catch (Exception e) {
                log.warn("清理过期会员失败 userId={}: {}", userId, e.getMessage());
            }
            return MemberLevel.FREE.name();
        }
        return MemberLevel.fromName(level).name();
    }

    @Override
    public MemberPlanVO update(MemberPlanUpdateDTO dto) {
        MemberLevel level = MemberLevel.fromName(dto.getLevel());
        MemberPlan plan = memberPlanMapper.selectOne(new LambdaQueryWrapper<MemberPlan>()
                .eq(MemberPlan::getLevel, level.name()));
        if (plan == null) {
            throw new RuntimeException("会员档位不存在，请先执行初始化脚本");
        }
        if (StrUtil.isNotBlank(dto.getLevelName())) {
            plan.setLevelName(StrUtil.trim(dto.getLevelName()));
        }
        plan.setDescription(StrUtil.trimToNull(dto.getDescription()));
        if (dto.getPriceMonth() != null) {
            if (dto.getPriceMonth().compareTo(BigDecimal.ZERO) < 0) {
                throw new RuntimeException("价格不能为负数");
            }
            plan.setPriceMonth(dto.getPriceMonth());
        }
        if (dto.getMonitorGroupLimit() != null) {
            plan.setMonitorGroupLimit(normalizeLimit(dto.getMonitorGroupLimit(), "监控分组上限"));
        }
        if (dto.getMonitorItemLimit() != null) {
            plan.setMonitorItemLimit(normalizeLimit(dto.getMonitorItemLimit(), "监控饰品上限"));
        }
        if (dto.getOpenApiTokenLimit() != null) {
            plan.setOpenApiTokenLimit(normalizeLimit(dto.getOpenApiTokenLimit(), "令牌数量上限"));
        }
        if (dto.getOpenApiRateLimitPerMinute() != null) {
            plan.setOpenApiRateLimitPerMinute(normalizeLimit(dto.getOpenApiRateLimitPerMinute(), "每分钟调用上限"));
        }
        if (dto.getAiMonthlyLimit() != null) {
            plan.setAiMonthlyLimit(normalizeLimit(dto.getAiMonthlyLimit(), "AI 每月次数"));
        }
        if (dto.getOpenApiEnabled() != null) {
            plan.setOpenApiEnabled(dto.getOpenApiEnabled() == 1 ? 1 : 0);
        }
        if (dto.getSortOrder() != null) {
            plan.setSortOrder(dto.getSortOrder());
        }
        if (dto.getStatus() != null) {
            plan.setStatus(dto.getStatus() == 1 ? 1 : 0);
        }
        if (plan.getOpenApiEnabled() != null && plan.getOpenApiEnabled() == 0
                && plan.getOpenApiTokenLimit() != null && plan.getOpenApiTokenLimit() > 0) {
            plan.setOpenApiTokenLimit(0);
        }
        memberPlanMapper.updateById(plan);
        cacheService.delete(CacheKeys.MEMBER_PLANS);
        return BeanUtil.copyProperties(plan, MemberPlanVO.class);
    }

    /**
     * 读取缓存的档位列表，未命中时从库里加载并按排序返回。
     * @return 档位视图列表
     */
    private List<MemberPlanVO> loadPlans() {
        Optional<List<MemberPlanVO>> cached = cacheService.get(CacheKeys.MEMBER_PLANS,
                new com.fasterxml.jackson.core.type.TypeReference<List<MemberPlanVO>>() {
                });
        if (cached.isPresent() && CollUtil.isNotEmpty(cached.get())) {
            return cached.get();
        }
        List<MemberPlanVO> plans = new ArrayList<>();
        try {
            List<MemberPlan> rows = memberPlanMapper.selectList(new LambdaQueryWrapper<MemberPlan>());
            for (MemberPlan row : rows) {
                plans.add(BeanUtil.copyProperties(row, MemberPlanVO.class));
            }
        } catch (Exception e) {
            log.warn("读取会员档位失败（可能尚未执行 member_rbac.sql），使用默认三档: {}", e.getMessage());
            plans.clear();
        }
        plans.sort(Comparator.comparing(MemberPlanVO::getSortOrder,
                Comparator.nullsLast(Comparator.naturalOrder())));
        if (plans.isEmpty()) {
            plans.addAll(defaultPlans());
        }
        cacheService.set(CacheKeys.MEMBER_PLANS, plans, PLAN_CACHE_HOURS, TimeUnit.HOURS);
        return plans;
    }

    /**
     * 库中档位缺失时的兜底配置，避免界面空白。
     * @param level 等级
     * @return 兜底档位
     */
    private MemberPlan fallbackPlan(MemberLevel level) {
        for (MemberPlanVO plan : defaultPlans()) {
            if (level.name().equals(plan.getLevel())) {
                return BeanUtil.copyProperties(plan, MemberPlan.class);
            }
        }
        return BeanUtil.copyProperties(defaultPlans().get(0), MemberPlan.class);
    }

    private List<MemberPlanVO> defaultPlans() {
        List<MemberPlanVO> plans = new ArrayList<>();
        plans.add(defaultPlan(MemberLevel.FREE, "免费版", "体验基础监控，随用随走", new BigDecimal("0.00"),
                3, 20, 0, 0, 0, 50, 1));
        plans.add(defaultPlan(MemberLevel.PLUS, "进阶版", "更多监控额度与开放接口", new BigDecimal("388.00"),
                10, 200, 1, 3, 120, 1000, 2));
        plans.add(defaultPlan(MemberLevel.PRO, "专业版", "监控不限量，接口更高频", new BigDecimal("888.00"),
                -1, 1000, 1, 10, 600, 5000, 3));
        return plans;
    }

    private MemberPlanVO defaultPlan(MemberLevel level, String name, String description, BigDecimal price,
                                     int groupLimit, int itemLimit, int apiEnabled, int tokenLimit,
                                     int rateLimit, int aiLimit, int sortOrder) {
        MemberPlanVO vo = new MemberPlanVO();
        vo.setLevel(level.name());
        vo.setLevelName(name);
        vo.setDescription(description);
        vo.setPriceMonth(price);
        vo.setMonitorGroupLimit(groupLimit);
        vo.setMonitorItemLimit(itemLimit);
        vo.setOpenApiEnabled(apiEnabled);
        vo.setOpenApiTokenLimit(tokenLimit);
        vo.setOpenApiRateLimitPerMinute(rateLimit);
        vo.setAiMonthlyLimit(aiLimit);
        vo.setSortOrder(sortOrder);
        vo.setStatus(1);
        return vo;
    }

    private int normalizeLimit(Integer value, String label) {
        if (value == null) {
            return MemberPlan.UNLIMITED;
        }
        if (value < MemberPlan.UNLIMITED) {
            throw new RuntimeException(label + "不能小于 -1");
        }
        return value;
    }
}
