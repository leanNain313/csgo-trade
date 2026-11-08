package com.csgo.trading.service.member.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.dto.member.MemberRedeemGenerateDTO;
import com.csgo.trading.entity.member.MemberRedeemCode;
import com.csgo.trading.entity.member.MemberSubscription;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.enums.MemberLevel;
import com.csgo.trading.mapper.member.MemberRedeemCodeMapper;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.member.MemberRedeemCodeService;
import com.csgo.trading.service.member.MemberService;
import com.csgo.trading.vo.member.MemberRedeemCodeVO;
import com.csgo.trading.vo.member.MemberRedeemResultVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 会员兑换码实现。
 * <p>
 * 兑换码字符集去掉了容易混淆的 I、O、0、1。核销时对兑换码行加悲观锁，
 * 保证并发提交也只会成功一次；核销成功后统一走 {@link MemberService#apply} 写入会员与订阅记录。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class MemberRedeemCodeServiceImpl implements MemberRedeemCodeService {

    private static final String CODE_CHARSET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final String CODE_PREFIX = "CSGO";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MemberRedeemCodeMapper memberRedeemCodeMapper;
    private final UserMapper userMapper;
    private final MemberService memberService;
    private final MemberPlanService memberPlanService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<MemberRedeemCodeVO> generate(MemberRedeemGenerateDTO dto, Long operatorId) {
        MemberLevel level = MemberLevel.fromName(dto.getLevel());
        if (level == MemberLevel.FREE) {
            throw new RuntimeException("免费版无需兑换码，请选择 PLUS 或 PRO");
        }
        int quantity = dto.getQuantity() == null ? 1 : dto.getQuantity();
        int durationDays = dto.getDurationDays() == null ? 30 : dto.getDurationDays();
        if (dto.getExpireTime() != null && dto.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("兑换码有效期必须晚于当前时间");
        }
        String batchNo = "B" + RandomUtil.randomNumbers(10);
        LocalDateTime now = LocalDateTime.now();
        List<MemberRedeemCodeVO> created = new ArrayList<>();
        for (int i = 0; i < quantity; i++) {
            MemberRedeemCode entity = new MemberRedeemCode();
            entity.setCode(nextCode());
            entity.setLevel(level.name());
            entity.setDurationDays(durationDays);
            entity.setStatus(MemberRedeemCode.UNUSED);
            entity.setExpireTime(dto.getExpireTime());
            entity.setBatchNo(batchNo);
            entity.setRemark(StrUtil.trimToNull(dto.getRemark()));
            entity.setCreateBy(operatorId);
            entity.setCreateTime(now);
            entity.setUpdateTime(now);
            try {
                memberRedeemCodeMapper.insert(entity);
            } catch (DuplicateKeyException ex) {
                entity.setCode(nextCode());
                memberRedeemCodeMapper.insert(entity);
            }
            created.add(toVO(entity, null));
        }
        return created;
    }

    @Override
    public PageResult<MemberRedeemCodeVO> page(Long current, Long size, String level, String status, String keyword) {
        long pageNo = current == null || current < 1 ? 1 : current;
        long pageSize = size == null || size < 1 ? 10 : Math.min(size, 200);
        LambdaQueryWrapper<MemberRedeemCode> wrapper = new LambdaQueryWrapper<MemberRedeemCode>()
                .eq(StrUtil.isNotBlank(level), MemberRedeemCode::getLevel,
                        level == null ? null : MemberLevel.fromName(level).name())
                .eq(StrUtil.isNotBlank(status), MemberRedeemCode::getStatus, status)
                .orderByDesc(MemberRedeemCode::getId);
        if (StrUtil.isNotBlank(keyword)) {
            String trimmed = keyword.trim();
            wrapper.and(w -> w.like(MemberRedeemCode::getCode, trimmed).or().like(MemberRedeemCode::getBatchNo, trimmed));
        }
        Page<MemberRedeemCode> page = memberRedeemCodeMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        List<MemberRedeemCode> rows = page.getRecords();
        Map<Long, String> usernames = usernameMap(rows);
        List<MemberRedeemCodeVO> records = new ArrayList<>();
        for (MemberRedeemCode row : rows) {
            records.add(toVO(row, usernames.get(row.getUsedByUserId())));
        }
        return PageResult.of(records, page.getTotal(), pageNo, pageSize);
    }

    @Override
    public void disable(Long id) {
        MemberRedeemCode code = id == null ? null : memberRedeemCodeMapper.selectById(id);
        if (code == null) {
            throw new RuntimeException("兑换码不存在");
        }
        if (!MemberRedeemCode.UNUSED.equals(code.getStatus())) {
            throw new RuntimeException("只有未使用的兑换码可以停用");
        }
        memberRedeemCodeMapper.update(null, new LambdaUpdateWrapper<MemberRedeemCode>()
                .eq(MemberRedeemCode::getId, id)
                .set(MemberRedeemCode::getStatus, MemberRedeemCode.DISABLED)
                .set(MemberRedeemCode::getUpdateTime, LocalDateTime.now()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MemberRedeemResultVO redeem(Long userId, String code) {
        String normalized = normalizeCode(code);
        if (StrUtil.isBlank(normalized)) {
            throw new RuntimeException("请输入兑换码");
        }
        MemberRedeemCode entity = memberRedeemCodeMapper.selectOne(new LambdaQueryWrapper<MemberRedeemCode>()
                .eq(MemberRedeemCode::getCode, normalized)
                .last("FOR UPDATE"));
        if (entity == null) {
            throw new RuntimeException("兑换码不存在");
        }
        if (MemberRedeemCode.USED.equals(entity.getStatus())) {
            throw new RuntimeException("该兑换码已被使用");
        }
        if (MemberRedeemCode.DISABLED.equals(entity.getStatus())) {
            throw new RuntimeException("该兑换码已停用");
        }
        LocalDateTime now = LocalDateTime.now();
        if (entity.getExpireTime() != null && entity.getExpireTime().isBefore(now)) {
            throw new RuntimeException("该兑换码已过期");
        }
        int updated = memberRedeemCodeMapper.update(null, new LambdaUpdateWrapper<MemberRedeemCode>()
                .eq(MemberRedeemCode::getId, entity.getId())
                .eq(MemberRedeemCode::getStatus, MemberRedeemCode.UNUSED)
                .set(MemberRedeemCode::getStatus, MemberRedeemCode.USED)
                .set(MemberRedeemCode::getUsedByUserId, userId)
                .set(MemberRedeemCode::getUsedTime, now)
                .set(MemberRedeemCode::getUpdateTime, now));
        if (updated == 0) {
            throw new RuntimeException("该兑换码已被使用");
        }
        LocalDateTime end = memberService.apply(userId, entity.getLevel(), entity.getDurationDays(), null,
                MemberSubscription.SOURCE_REDEEM, entity.getId(), null, "兑换码 " + entity.getCode());
        MemberPlanLevelText levelText = resolveLevelText(entity.getLevel());
        MemberRedeemResultVO result = new MemberRedeemResultVO();
        result.setLevel(levelText.level());
        result.setLevelName(levelText.name());
        result.setAddedDays(entity.getDurationDays());
        result.setExpireTime(end == null ? null : end.format(TIME_FORMAT));
        result.setMessage(String.format("兑换成功，%s会员已延长 %d 天", levelText.name(), entity.getDurationDays()));
        return result;
    }

    /**
     * 生成一个未占用的兑换码，最多重试 5 次。
     * @return 新兑换码
     */
    private String nextCode() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String candidate = CODE_PREFIX + "-" + RandomUtil.randomString(CODE_CHARSET, 4)
                    + "-" + RandomUtil.randomString(CODE_CHARSET, 4);
            Long exists = memberRedeemCodeMapper.selectCount(new LambdaQueryWrapper<MemberRedeemCode>()
                    .eq(MemberRedeemCode::getCode, candidate));
            if (exists == null || exists == 0) {
                return candidate;
            }
        }
        throw new RuntimeException("兑换码生成失败，请重试");
    }

    private String normalizeCode(String code) {
        if (code == null) {
            return null;
        }
        return code.trim().toUpperCase().replace(" ", "");
    }

    private Map<Long, String> usernameMap(List<MemberRedeemCode> rows) {
        Set<Long> ids = new HashSet<>();
        for (MemberRedeemCode row : rows) {
            if (row.getUsedByUserId() != null) {
                ids.add(row.getUsedByUserId());
            }
        }
        Map<Long, String> names = new HashMap<>();
        if (ids.isEmpty()) {
            return names;
        }
        List<User> users = userMapper.selectBatchIds(ids);
        if (CollUtil.isNotEmpty(users)) {
            for (User user : users) {
                names.put(user.getId(), user.getUsername());
            }
        }
        return names;
    }

    private MemberRedeemCodeVO toVO(MemberRedeemCode entity, String usedByUsername) {
        MemberRedeemCodeVO vo = BeanUtil.copyProperties(entity, MemberRedeemCodeVO.class);
        vo.setUsedByUsername(usedByUsername);
        return vo;
    }

    private MemberPlanLevelText resolveLevelText(String level) {
        MemberLevel target = MemberLevel.fromName(level);
        String name = memberPlanService.planByLevel(target.name()).getLevelName();
        return new MemberPlanLevelText(target.name(), name);
    }

    /**
     * 等级编码与展示名的组合，避免在核销流程里重复解析。
     * @param level 等级编码
     * @param name 等级名称
     */
    private record MemberPlanLevelText(String level, String name) {
    }
}
