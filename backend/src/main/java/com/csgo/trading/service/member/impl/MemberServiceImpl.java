package com.csgo.trading.service.member.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.csgo.trading.dto.member.MemberGrantDTO;
import com.csgo.trading.dto.user.UserAuthCache;
import com.csgo.trading.entity.member.MemberPlan;
import com.csgo.trading.entity.member.MemberSubscription;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.enums.MemberLevel;
import com.csgo.trading.mapper.member.MemberSubscriptionMapper;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.member.MemberQuotaService;
import com.csgo.trading.service.member.MemberService;
import com.csgo.trading.service.user.RbacService;
import com.csgo.trading.vo.member.MemberPlanVO;
import com.csgo.trading.vo.member.MemberSnapshotVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 会员服务实现。
 * <p>
 * 开通规则：同等级且未过期时在原到期时间上顺延；升级、降级或已过期时从当前时间起算。
 * 变为 FREE 会清空到期时间。每次变更都会写一条订阅记录，便于审计。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private final UserMapper userMapper;
    private final MemberSubscriptionMapper memberSubscriptionMapper;
    private final MemberPlanService memberPlanService;
    private final MemberQuotaService memberQuotaService;
    private final RbacService rbacService;

    @Override
    public MemberSnapshotVO snapshot(Long userId) {
        User user = requireUser(userId);
        String level = memberPlanService.effectiveLevel(userId);
        MemberPlan plan = memberPlanService.planByLevel(level);
        MemberSnapshotVO snapshot = new MemberSnapshotVO();
        snapshot.setUserId(user.getId());
        snapshot.setUsername(user.getUsername());
        UserAuthCache auth = rbacService.auth(userId, user.getRole());
        snapshot.setRole(auth.getPrimaryRole() != null ? auth.getPrimaryRole() : user.getRole());
        snapshot.setMemberLevel(level);
        snapshot.setMemberLevelName(plan.getLevelName());
        snapshot.setMemberExpireTime(user.getMemberExpireTime());
        snapshot.setExpired(user.getMemberExpireTime() != null && user.getMemberExpireTime().isBefore(LocalDateTime.now()));
        snapshot.setPlan(BeanUtil.copyProperties(plan, MemberPlanVO.class));
        snapshot.setUsage(memberQuotaService.usage(userId, plan));
        snapshot.setRoles(new ArrayList<>(auth.getRoles()));
        snapshot.setPermissions(new ArrayList<>(auth.getPermissions()));
        return snapshot;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberSnapshotVO grant(Long userId, MemberGrantDTO dto, Long operatorId) {
        apply(userId, dto.getLevel(), dto.getDurationDays(), dto.getExpireTime(),
                MemberSubscription.SOURCE_ADMIN, null, operatorId, dto.getRemark());
        return snapshot(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LocalDateTime apply(Long userId, String level, Integer durationDays, LocalDateTime expireTime,
                               String source, Long codeId, Long operatorId, String remark) {
        User user = requireUser(userId);
        MemberLevel target = MemberLevel.fromName(level);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end;
        int addedDays;
        if (target == MemberLevel.FREE) {
            end = null;
            addedDays = 0;
        } else if (expireTime != null) {
            if (!expireTime.isAfter(now)) {
                throw new RuntimeException("到期时间必须晚于当前时间");
            }
            end = expireTime;
            addedDays = (int) Math.max(java.time.Duration.between(now, expireTime).toDays(), 1);
        } else {
            if (durationDays == null || durationDays <= 0) {
                throw new RuntimeException("开通时长必须大于 0 天");
            }
            addedDays = durationDays;
            boolean sameLevelActive = user.getMemberExpireTime() != null
                    && user.getMemberExpireTime().isAfter(now)
                    && target.name().equals(MemberLevel.fromName(user.getMemberLevel()).name());
            LocalDateTime base = sameLevelActive ? user.getMemberExpireTime() : now;
            end = base.plusDays(durationDays);
        }
        User patch = new User();
        patch.setId(userId);
        patch.setMemberLevel(target.name());
        userMapper.updateById(patch);
        userMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getMemberExpireTime, end));

        MemberSubscription subscription = new MemberSubscription();
        subscription.setUserId(userId);
        subscription.setLevel(target.name());
        subscription.setStartTime(now);
        subscription.setEndTime(end == null ? now : end);
        subscription.setSource(StrUtil.blankToDefault(source, MemberSubscription.SOURCE_ADMIN));
        subscription.setCodeId(codeId);
        subscription.setOperatorId(operatorId);
        subscription.setRemark(StrUtil.trimToNull(remark));
        subscription.setCreateTime(now);
        memberSubscriptionMapper.insert(subscription);
        return end;
    }

    private User requireUser(Long userId) {
        User user = userId == null ? null : userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        return user;
    }
}
