package com.csgo.trading.service.monitor.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.csgo.trading.dto.monitor.ItemMonitorGroupSaveDTO;
import com.csgo.trading.dto.monitor.ItemMonitorGroupUpdateDTO;
import com.csgo.trading.entity.monitor.ItemMonitor;
import com.csgo.trading.entity.monitor.ItemMonitorGroup;
import com.csgo.trading.mapper.monitor.ItemMonitorGroupMapper;
import com.csgo.trading.mapper.monitor.ItemMonitorMapper;
import com.csgo.trading.service.member.MemberQuotaService;
import com.csgo.trading.service.monitor.ItemMonitorGroupService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.monitor.ItemMonitorGroupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 饰品监控分组实现。
 * <p>
 * 创建人只从 {@link UserContext} 读取用户 ID。删除分组时连带删除该用户在此分组下的监控记录，不删除已入库的 K 线。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class ItemMonitorGroupServiceImpl implements ItemMonitorGroupService {

    private final ItemMonitorGroupMapper itemMonitorGroupMapper;
    private final ItemMonitorMapper itemMonitorMapper;
    private final MemberQuotaService memberQuotaService;

    /**
     * 列出当前用户的分组，并统计每个分组的监控数量。
     * @return 分组视图列表
     * @throws RuntimeException 未登录
     */
    @Override
    public List<ItemMonitorGroupVO> listMine() {
        Long userId = requireUserId();
        List<ItemMonitorGroup> groups = itemMonitorGroupMapper.selectList(new LambdaQueryWrapper<ItemMonitorGroup>()
                .eq(ItemMonitorGroup::getUserId, userId)
                .orderByAsc(ItemMonitorGroup::getSortOrder)
                .orderByAsc(ItemMonitorGroup::getId));
        if (CollUtil.isEmpty(groups)) {
            return List.of();
        }
        Map<Long, Long> countMap = countByGroup(userId);
        return groups.stream().map(group -> {
            ItemMonitorGroupVO vo = BeanUtil.copyProperties(group, ItemMonitorGroupVO.class);
            vo.setItemCount(countMap.getOrDefault(group.getId(), 0L));
            return vo;
        }).toList();
    }

    /**
     * 新建分组。重名先查一次，并发冲突再由唯一索引兜底。
     * @param dto 分组名称与备注
     * @return 新建分组视图
     * @throws RuntimeException 未登录、名称为空或名称已存在
     */
    @Override
    public ItemMonitorGroupVO create(ItemMonitorGroupSaveDTO dto) {
        Long userId = requireUserId();
        memberQuotaService.assertMonitorGroupQuota(userId);
        String groupName = normalizeGroupName(dto.getGroupName());
        assertGroupNameAvailable(userId, groupName, null);
        LocalDateTime now = LocalDateTime.now();
        ItemMonitorGroup group = new ItemMonitorGroup();
        group.setUserId(userId);
        group.setGroupName(groupName);
        group.setRemark(normalizeRemark(dto.getRemark()));
        group.setSortOrder(nextSortOrder(userId));
        group.setStatus(1);
        group.setCreateTime(now);
        group.setUpdateTime(now);
        try {
            itemMonitorGroupMapper.insert(group);
        } catch (DuplicateKeyException ex) {
            throw new RuntimeException("分组名称已存在");
        }
        ItemMonitorGroupVO vo = BeanUtil.copyProperties(group, ItemMonitorGroupVO.class);
        vo.setItemCount(0L);
        return vo;
    }

    /**
     * 更新分组名称和备注。
     * @param dto 分组 ID、新名称、新备注
     * @throws RuntimeException 未登录、无权或重名
     */
    @Override
    public void update(ItemMonitorGroupUpdateDTO dto) {
        Long userId = requireUserId();
        ItemMonitorGroup existing = requireOwned(userId, dto.getId());
        String groupName = normalizeGroupName(dto.getGroupName());
        assertGroupNameAvailable(userId, groupName, existing.getId());
        LocalDateTime now = LocalDateTime.now();
        itemMonitorGroupMapper.update(null, new LambdaUpdateWrapper<ItemMonitorGroup>()
                .eq(ItemMonitorGroup::getId, existing.getId())
                .eq(ItemMonitorGroup::getUserId, userId)
                .set(ItemMonitorGroup::getGroupName, groupName)
                .set(ItemMonitorGroup::getRemark, normalizeRemark(dto.getRemark()))
                .set(ItemMonitorGroup::getUpdateTime, now));
    }

    /**
     * 删除分组及其下属于当前用户的监控记录。已入库的 K 线保留。
     * @param id 分组主键
     * @throws RuntimeException 未登录或无权
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Long userId = requireUserId();
        ItemMonitorGroup existing = requireOwned(userId, id);
        itemMonitorMapper.delete(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getUserId, userId)
                .eq(ItemMonitor::getGroupId, existing.getId()));
        itemMonitorGroupMapper.delete(new LambdaQueryWrapper<ItemMonitorGroup>()
                .eq(ItemMonitorGroup::getId, existing.getId())
                .eq(ItemMonitorGroup::getUserId, userId));
    }

    /**
     * 按分组汇总当前用户的监控条数。
     * @param userId 当前用户 ID
     * @return key 为分组 ID，value 为条数
     */
    private Map<Long, Long> countByGroup(Long userId) {
        List<ItemMonitor> rows = itemMonitorMapper.selectList(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getUserId, userId)
                .select(ItemMonitor::getGroupId));
        Map<Long, Long> countMap = new HashMap<>();
        if (CollUtil.isEmpty(rows)) {
            return countMap;
        }
        for (ItemMonitor row : rows) {
            if (row.getGroupId() == null) {
                continue;
            }
            countMap.merge(row.getGroupId(), 1L, Long::sum);
        }
        return countMap;
    }

    /**
     * 读取并校验分组属于当前用户。
     * @param userId 当前用户 ID
     * @param id 分组主键
     * @return 分组实体
     * @throws RuntimeException 分组不存在或不属于该用户
     */
    private ItemMonitorGroup requireOwned(Long userId, Long id) {
        ItemMonitorGroup group = itemMonitorGroupMapper.selectOne(new LambdaQueryWrapper<ItemMonitorGroup>()
                .eq(ItemMonitorGroup::getId, id)
                .eq(ItemMonitorGroup::getUserId, userId));
        if (group == null) {
            throw new RuntimeException("分组不存在或无权操作");
        }
        return group;
    }

    /**
     * 同一用户下分组名不可重复。更新时排除自身。
     * @param userId 当前用户 ID
     * @param groupName 已整理的分组名
     * @param excludeId 更新时排除的分组 ID，新建时为 null
     */
    private void assertGroupNameAvailable(Long userId, String groupName, Long excludeId) {
        LambdaQueryWrapper<ItemMonitorGroup> wrapper = new LambdaQueryWrapper<ItemMonitorGroup>()
                .eq(ItemMonitorGroup::getUserId, userId)
                .eq(ItemMonitorGroup::getGroupName, groupName);
        if (excludeId != null) {
            wrapper.ne(ItemMonitorGroup::getId, excludeId);
        }
        Long count = itemMonitorGroupMapper.selectCount(wrapper);
        if (count != null && count > 0) {
            throw new RuntimeException("分组名称已存在");
        }
    }

    /**
     * 新分组排在当前用户已有分组之后。
     * @param userId 当前用户 ID
     * @return 下一个排序值
     */
    private int nextSortOrder(Long userId) {
        List<ItemMonitorGroup> groups = itemMonitorGroupMapper.selectList(new LambdaQueryWrapper<ItemMonitorGroup>()
                .eq(ItemMonitorGroup::getUserId, userId)
                .select(ItemMonitorGroup::getSortOrder));
        int max = -1;
        if (CollUtil.isNotEmpty(groups)) {
            for (ItemMonitorGroup group : groups) {
                if (group.getSortOrder() != null && group.getSortOrder() > max) {
                    max = group.getSortOrder();
                }
            }
        }
        return max + 1;
    }

    /**
     * 去掉分组名首尾空格。
     * @param groupName 原始名称
     * @return 整理后的名称
     * @throws RuntimeException 名称为空
     */
    private String normalizeGroupName(String groupName) {
        String name = StrUtil.trim(groupName);
        if (StrUtil.isBlank(name)) {
            throw new RuntimeException("分组名称不能为空");
        }
        return name;
    }

    /**
     * 空白备注视为未填写。
     * @param remark 原始备注
     * @return 整理后的备注，空白时为 null
     */
    private String normalizeRemark(String remark) {
        if (remark == null) {
            return null;
        }
        String value = StrUtil.trim(remark);
        return StrUtil.isBlank(value) ? null : value;
    }

    /**
     * 取当前登录用户 ID。
     * @return 用户 ID
     * @throws RuntimeException 未登录
     */
    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RuntimeException("请先登录");
        }
        return userId;
    }
}
