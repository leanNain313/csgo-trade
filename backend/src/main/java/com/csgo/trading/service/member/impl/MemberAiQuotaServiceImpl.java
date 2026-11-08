package com.csgo.trading.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.csgo.trading.entity.member.MemberAiUsage;
import com.csgo.trading.mapper.member.MemberAiUsageMapper;
import com.csgo.trading.service.member.MemberAiQuotaService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;

/**
 * AI 月度次数统计实现（预留）。
 * <p>
 * 数据库唯一键为 user_id + period。先尝试插入，若并发创建撞唯一键则原子累加，
 * 从而避免多请求同时初始化时覆盖使用次数。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class MemberAiQuotaServiceImpl implements MemberAiQuotaService {

    private final MemberAiUsageMapper memberAiUsageMapper;

    @Override
    public int usedThisMonth(Long userId) {
        if (userId == null) {
            return 0;
        }
        MemberAiUsage usage = find(userId, currentPeriod());
        return usage == null || usage.getUsedCount() == null ? 0 : usage.getUsedCount();
    }

    @Override
    public int remainingThisMonth(Long userId, int monthlyLimit) {
        if (monthlyLimit < 0) {
            return -1;
        }
        return Math.max(monthlyLimit - usedThisMonth(userId), 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int consume(Long userId, int delta) {
        if (userId == null) {
            throw new RuntimeException("请先登录");
        }
        if (delta <= 0) {
            throw new RuntimeException("使用次数必须大于零");
        }
        String period = currentPeriod();
        MemberAiUsage usage = find(userId, period);
        if (usage == null) {
            usage = new MemberAiUsage();
            usage.setUserId(userId);
            usage.setPeriod(period);
            usage.setUsedCount(delta);
            usage.setUpdateTime(LocalDateTime.now());
            try {
                memberAiUsageMapper.insert(usage);
                return delta;
            } catch (org.springframework.dao.DuplicateKeyException ignored) {
                // A concurrent request initialized the same user/month row; the atomic update below handles it.
            }
        }
        memberAiUsageMapper.update(null, new LambdaUpdateWrapper<MemberAiUsage>()
                .eq(MemberAiUsage::getUserId, userId)
                .eq(MemberAiUsage::getPeriod, period)
                .setSql("used_count = used_count + " + delta)
                .set(MemberAiUsage::getUpdateTime, LocalDateTime.now()));
        return usedThisMonth(userId);
    }

    private MemberAiUsage find(Long userId, String period) {
        return memberAiUsageMapper.selectOne(new LambdaQueryWrapper<MemberAiUsage>()
                .eq(MemberAiUsage::getUserId, userId)
                .eq(MemberAiUsage::getPeriod, period)
                .last("LIMIT 1"));
    }

    private String currentPeriod() {
        return YearMonth.now().toString();
    }
}
