package com.csgo.trading.service.monitor.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.csgo.trading.dto.monitor.ItemMonitorImportDTO;
import com.csgo.trading.dto.monitor.ItemMonitorSaveDTO;
import com.csgo.trading.dto.monitor.ItemMonitorSortDTO;
import com.csgo.trading.dto.monitor.ItemMonitorUpdateDTO;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.entity.monitor.ItemMonitor;
import com.csgo.trading.entity.monitor.ItemMonitorGroup;
import com.csgo.trading.entity.trade.Item;
import com.csgo.trading.mapper.monitor.ItemMonitorGroupMapper;
import com.csgo.trading.mapper.monitor.ItemMonitorMapper;
import com.csgo.trading.mapper.trade.ItemMapper;
import com.csgo.trading.service.item.MarketItemImageService;
import com.csgo.trading.service.item.MarketItemService;
import com.csgo.trading.service.market.ItemKlineService;
import com.csgo.trading.service.member.MemberQuotaService;
import com.csgo.trading.service.monitor.ItemMonitorService;
import com.csgo.trading.service.monitor.MonitorPriceService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.monitor.ItemMonitorImportVO;
import com.csgo.trading.vo.monitor.ItemMonitorVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 饰品监控记录实现。
 * <p>
 * 加入监控时只信任市场目录中的名称、英文名、图片和磨损。
 * 从库存导入时，还会核对饰品属于当前用户的未售出库存。
 * 任何按主键的读写都同时带上当前用户 ID。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class ItemMonitorServiceImpl implements ItemMonitorService {

    private final ItemMonitorMapper itemMonitorMapper;
    private final ItemMonitorGroupMapper itemMonitorGroupMapper;
    private final ItemMapper itemMapper;
    private final MarketItemService marketItemService;
    private final MarketItemImageService marketItemImageService;
    private final MonitorPriceService monitorPriceService;
    private final ItemKlineService itemKlineService;
    private final MemberQuotaService memberQuotaService;

    /**
     * 列出当前用户某个分组中的监控饰品。
     * 返回前补齐缺失图片，并从市价缓存填充当前市场价。
     * @param groupId 分组主键
     * @return 监控视图列表
     * @throws RuntimeException 未登录，或分组不属于当前用户
     */
    @Override
    public List<ItemMonitorVO> listByGroup(Long groupId) {
        Long userId = requireUserId();
        requireOwnedGroup(userId, groupId);
        List<ItemMonitor> rows = itemMonitorMapper.selectList(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getUserId, userId)
                .eq(ItemMonitor::getGroupId, groupId)
                .orderByAsc(ItemMonitor::getSortOrder)
                .orderByDesc(ItemMonitor::getId));
        if (CollUtil.isEmpty(rows)) {
            return List.of();
        }
        List<ItemMonitorVO> items = rows.stream()
                .map(row -> BeanUtil.copyProperties(row, ItemMonitorVO.class))
                .toList();
        backfillImages(items);
        monitorPriceService.attachPrices(items);
        return items;
    }

    /**
     * 从市场目录拷贝核心字段后写入监控表。
     * @param dto 分组、goodId 与备注
     * @return 新建监控视图
     * @throws RuntimeException 分组无权、目录无效或重复添加
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ItemMonitorVO create(ItemMonitorSaveDTO dto) {
        Long userId = requireUserId();
        memberQuotaService.assertMonitorItemQuota(userId, 1);
        ItemMonitorGroup group = requireOwnedGroup(userId, dto.getGroupId());
        MarketItem marketItem = requireActiveMarketItem(dto.getGoodId());
        assertNotExists(userId, group.getId(), marketItem.getGoodId());
        try {
            ItemMonitor monitor = insertSnapshot(userId, group.getId(), marketItem, dto.getRemark(), LocalDateTime.now());
            itemKlineService.enqueueOnJoin(marketItem.getGoodId());
            return BeanUtil.copyProperties(monitor, ItemMonitorVO.class);
        } catch (DuplicateKeyException ex) {
            throw new RuntimeException("该分组已添加过此饰品");
        }
    }

    /**
     * 按目录快照插入一条监控记录。备注为空时不写备注。
     * @param userId 当前用户 ID
     * @param groupId 分组 ID
     * @param marketItem 已校验的市场目录
     * @param remark 可选备注
     * @param now 写入时间
     * @return 插入后的实体，含数据库主键
     */
    private ItemMonitor insertSnapshot(Long userId, Long groupId, MarketItem marketItem, String remark, LocalDateTime now) {
        ItemMonitor monitor = new ItemMonitor();
        monitor.setUserId(userId);
        monitor.setGroupId(groupId);
        monitor.setGoodId(marketItem.getGoodId());
        monitor.setName(marketItem.getName());
        monitor.setMarketHashName(marketItem.getMarketHashName());
        monitor.setImageUrl(marketItem.getImageUrl());
        monitor.setWearLevel(marketItem.getWearLevel());
        monitor.setRemark(normalizeRemark(remark));
        monitor.setSortOrder(nextSortOrder(userId, groupId));
        monitor.setStatus(1);
        monitor.setCreateTime(now);
        monitor.setUpdateTime(now);
        itemMonitorMapper.insert(monitor);
        return monitor;
    }

    /**
     * 去掉空值和重复 goodId，保留首次出现的顺序。
     * @param goodIds 原始列表
     * @return 去重后的列表
     * @throws RuntimeException 没有有效 goodId
     */
    private List<Integer> distinctGoodIds(List<Integer> goodIds) {
        List<Integer> distinct = new ArrayList<>();
        if (CollUtil.isEmpty(goodIds)) {
            throw new RuntimeException("请选择要导入的饰品");
        }
        Set<Integer> seen = new HashSet<>();
        for (Integer goodId : goodIds) {
            if (goodId == null || !seen.add(goodId)) {
                continue;
            }
            distinct.add(goodId);
        }
        if (distinct.isEmpty()) {
            throw new RuntimeException("请选择要导入的饰品");
        }
        return distinct;
    }

    /**
     * 查询这些 goodId 里，当前用户仍持有的部分。
     * @param userId 当前用户 ID
     * @param goodIds 待核对的 goodId
     * @return 持有中的 goodId 集合
     */
    private Set<Integer> findOwnedGoodIds(Long userId, List<Integer> goodIds) {
        List<Item> rows = itemMapper.selectList(new LambdaQueryWrapper<Item>()
                .eq(Item::getUserId, userId)
                .eq(Item::getIsSold, 0)
                .in(Item::getGoodId, goodIds)
                .select(Item::getGoodId));
        Set<Integer> owned = new HashSet<>();
        if (CollUtil.isEmpty(rows)) {
            return owned;
        }
        for (Item row : rows) {
            if (row.getGoodId() != null) {
                owned.add(row.getGoodId());
            }
        }
        return owned;
    }

    /**
     * 查询当前分组已经监控的 goodId。
     * @param userId 当前用户 ID
     * @param groupId 分组 ID
     * @param goodIds 待核对的 goodId
     * @return 已存在的 goodId 集合
     */
    private Set<Integer> findMonitoredGoodIds(Long userId, Long groupId, List<Integer> goodIds) {
        List<ItemMonitor> rows = itemMonitorMapper.selectList(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getUserId, userId)
                .eq(ItemMonitor::getGroupId, groupId)
                .in(ItemMonitor::getGoodId, goodIds)
                .select(ItemMonitor::getGoodId));
        Set<Integer> existing = new HashSet<>();
        if (CollUtil.isEmpty(rows)) {
            return existing;
        }
        for (ItemMonitor row : rows) {
            if (row.getGoodId() != null) {
                existing.add(row.getGoodId());
            }
        }
        return existing;
    }

    /**
     * 读取启用中的市场目录。导入和单条加入共用同一套快照校验。
     * @param goodId 饰品 good_id
     * @return 目录实体
     * @throws RuntimeException 目录不存在、已停用或缺少中文名
     */
    private MarketItem requireActiveMarketItem(Integer goodId) {
        MarketItem marketItem = marketItemService.getByGoodId(goodId);
        if (marketItem == null || marketItem.getStatus() == null || marketItem.getStatus() != 1) {
            throw new RuntimeException("饰品不在目录中或已停用，请从目录选择");
        }
        if (StrUtil.isBlank(marketItem.getName())) {
            throw new RuntimeException("饰品目录缺少中文名，暂时无法加入监控");
        }
        return marketItem;
    }

    /**
     * 校验库存归属后批量写入。已在分组中的 goodId 记为跳过。
     * @param dto 分组与 goodId 列表
     * @return 新增与跳过数量
     * @throws RuntimeException 饰品不属于本人库存，或目录不可用
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ItemMonitorImportVO importFromInventory(ItemMonitorImportDTO dto) {
        Long userId = requireUserId();
        ItemMonitorGroup group = requireOwnedGroup(userId, dto.getGroupId());
        List<Integer> goodIds = distinctGoodIds(dto.getGoodIds());
        Set<Integer> owned = findOwnedGoodIds(userId, goodIds);
        for (Integer goodId : goodIds) {
            if (!owned.contains(goodId)) {
                throw new RuntimeException("只能导入自己库存中的饰品");
            }
        }
        Set<Integer> existing = findMonitoredGoodIds(userId, group.getId(), goodIds);
        Set<Integer> pending = new HashSet<>();
        for (Integer goodId : goodIds) {
            if (!existing.contains(goodId)) {
                pending.add(goodId);
            }
        }
        memberQuotaService.assertMonitorItemQuota(userId, pending.size());
        int added = 0;
        int skipped = 0;
        LocalDateTime now = LocalDateTime.now();
        for (Integer goodId : goodIds) {
            if (existing.contains(goodId)) {
                skipped++;
                continue;
            }
            MarketItem marketItem = requireActiveMarketItem(goodId);
            try {
                insertSnapshot(userId, group.getId(), marketItem, null, now);
                itemKlineService.enqueueOnJoin(goodId);
                added++;
            } catch (DuplicateKeyException ex) {
                skipped++;
            }
        }
        ItemMonitorImportVO vo = new ItemMonitorImportVO();
        vo.setAddedCount(added);
        vo.setSkippedCount(skipped);
        return vo;
    }

    /**
     * 只更新备注，且必须命中当前用户的记录。
     * @param dto 记录 ID 与新备注
     * @throws RuntimeException 记录不存在或无权
     */
    @Override
    public void update(ItemMonitorUpdateDTO dto) {
        Long userId = requireUserId();
        ItemMonitor existing = requireOwned(userId, dto.getId());
        int rows = itemMonitorMapper.update(null, new LambdaUpdateWrapper<ItemMonitor>()
                .eq(ItemMonitor::getId, existing.getId())
                .eq(ItemMonitor::getUserId, userId)
                .set(ItemMonitor::getRemark, normalizeRemark(dto.getRemark()))
                .set(ItemMonitor::getUpdateTime, LocalDateTime.now()));
        if (rows == 0) {
            throw new RuntimeException("监控饰品不存在或无权操作");
        }
    }

    /**
     * 按提交顺序写回 sort_order。列表必须和分组内现有记录一一对应。
     * @param dto 分组和拖动后的记录 ID
     * @throws RuntimeException 未登录、无权，或顺序没有覆盖全部分组饰品
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sort(ItemMonitorSortDTO dto) {
        Long userId = requireUserId();
        ItemMonitorGroup group = requireOwnedGroup(userId, dto.getGroupId());
        List<Long> ids = dto.getIds();
        Set<Long> unique = new HashSet<>();
        for (Long id : ids) {
            if (id == null || !unique.add(id)) {
                throw new RuntimeException("饰品顺序不正确");
            }
        }
        List<ItemMonitor> rows = itemMonitorMapper.selectList(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getUserId, userId)
                .eq(ItemMonitor::getGroupId, group.getId())
                .select(ItemMonitor::getId));
        if (rows.size() != unique.size()) {
            throw new RuntimeException("请按当前分组的全部饰品提交顺序");
        }
        for (ItemMonitor row : rows) {
            if (!unique.contains(row.getId())) {
                throw new RuntimeException("请按当前分组的全部饰品提交顺序");
            }
        }
        LocalDateTime now = LocalDateTime.now();
        for (int index = 0; index < ids.size(); index++) {
            int updated = itemMonitorMapper.update(null, new LambdaUpdateWrapper<ItemMonitor>()
                    .eq(ItemMonitor::getId, ids.get(index))
                    .eq(ItemMonitor::getUserId, userId)
                    .eq(ItemMonitor::getGroupId, group.getId())
                    .set(ItemMonitor::getSortOrder, index)
                    .set(ItemMonitor::getUpdateTime, now));
            if (updated == 0) {
                throw new RuntimeException("监控饰品不存在或无权操作");
            }
        }
    }

    /**
     * 把目录饰品写入平台分组。已有时 K 的饰品只做差量同步。
     * @param goodId 饰品 good_id
     * @throws RuntimeException 非管理员、目录无效或平台已关注
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addPlatform(Integer goodId) {
        requireAdmin();
        MarketItem marketItem = requireActiveMarketItem(goodId);
        ItemMonitorGroup group = ensurePlatformGroup();
        assertNotExists(ItemMonitor.PLATFORM_USER_ID, group.getId(), marketItem.getGoodId());
        try {
            insertSnapshot(ItemMonitor.PLATFORM_USER_ID, group.getId(), marketItem, null, LocalDateTime.now());
            itemKlineService.enqueueOnJoin(marketItem.getGoodId());
        } catch (DuplicateKeyException ex) {
            throw new RuntimeException("平台已关注该饰品");
        }
    }

    /**
     * 删除平台关注记录。不删除用户关注，也不删除 K 线。
     * @param goodId 饰品 good_id
     * @throws RuntimeException 非管理员，或平台没有这条关注
     */
    @Override
    public void removePlatform(Integer goodId) {
        requireAdmin();
        if (goodId == null) {
            throw new RuntimeException("饰品不能为空");
        }
        int rows = itemMonitorMapper.delete(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getUserId, ItemMonitor.PLATFORM_USER_ID)
                .eq(ItemMonitor::getGoodId, goodId));
        if (rows == 0) {
            throw new RuntimeException("平台未关注该饰品");
        }
    }

    /**
     * 删除当前用户的一条监控记录。已入库的 K 线保留，再次加入时按差量同步。
     * @param id 监控记录主键
     * @throws RuntimeException 记录不存在或无权
     */
    @Override
    public void delete(Long id) {
        Long userId = requireUserId();
        int rows = itemMonitorMapper.delete(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getId, id)
                .eq(ItemMonitor::getUserId, userId));
        if (rows == 0) {
            throw new RuntimeException("监控饰品不存在或无权操作");
        }
    }

    /**
     * 确认分组属于当前用户。
     * @param userId 当前用户 ID
     * @param groupId 分组主键
     * @return 分组实体
     * @throws RuntimeException 分组不存在或不属于该用户
     */
    private ItemMonitorGroup requireOwnedGroup(Long userId, Long groupId) {
        if (groupId == null) {
            throw new RuntimeException("请选择分组");
        }
        ItemMonitorGroup group = itemMonitorGroupMapper.selectOne(new LambdaQueryWrapper<ItemMonitorGroup>()
                .eq(ItemMonitorGroup::getId, groupId)
                .eq(ItemMonitorGroup::getUserId, userId));
        if (group == null) {
            throw new RuntimeException("分组不存在或无权操作");
        }
        return group;
    }

    /**
     * 确认监控记录属于当前用户。
     * @param userId 当前用户 ID
     * @param id 监控记录主键
     * @return 监控实体
     * @throws RuntimeException 记录不存在或不属于该用户
     */
    private ItemMonitor requireOwned(Long userId, Long id) {
        ItemMonitor monitor = itemMonitorMapper.selectOne(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getId, id)
                .eq(ItemMonitor::getUserId, userId));
        if (monitor == null) {
            throw new RuntimeException("监控饰品不存在或无权操作");
        }
        return monitor;
    }

    /**
     * 同一用户、同一分组、同一 goodId 只能有一条。
     * @param userId 当前用户 ID
     * @param groupId 分组 ID
     * @param goodId 饰品 good_id
     */
    private void assertNotExists(Long userId, Long groupId, Integer goodId) {
        Long count = itemMonitorMapper.selectCount(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getUserId, userId)
                .eq(ItemMonitor::getGroupId, groupId)
                .eq(ItemMonitor::getGoodId, goodId));
        if (count != null && count > 0) {
            throw new RuntimeException("该分组已添加过此饰品");
        }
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

    /**
     * 监控记录没有图片时，优先把目录里已有的图片回写到监控表。
     * 目录也没有图片时，最多再入队 5 个补图任务。
     * @param items 当前列表
     */
    private void backfillImages(List<ItemMonitorVO> items) {
        int queued = 0;
        for (ItemMonitorVO item : items) {
            if (item.getGoodId() == null || StrUtil.isNotBlank(item.getImageUrl())) {
                continue;
            }
            MarketItem marketItem = marketItemService.getByGoodId(item.getGoodId());
            if (marketItem != null && StrUtil.isNotBlank(marketItem.getImageUrl())) {
                syncMonitorImage(item.getGoodId(), marketItem.getImageUrl());
                item.setImageUrl(marketItem.getImageUrl());
                continue;
            }
            if (queued >= 5) {
                continue;
            }
            marketItemImageService.ensureImageUrlByGoodId(item.getGoodId());
            queued++;
        }
    }

    /**
     * 把同一 goodId 的监控记录图片更新为目录图片。
     * @param goodId 饰品 good_id
     * @param imageUrl 图片地址
     */
    private void syncMonitorImage(Integer goodId, String imageUrl) {
        itemMonitorMapper.update(null, new LambdaUpdateWrapper<ItemMonitor>()
                .eq(ItemMonitor::getGoodId, goodId)
                .set(ItemMonitor::getImageUrl, imageUrl)
                .set(ItemMonitor::getUpdateTime, LocalDateTime.now()));
    }

    /**
     * 新记录排在当前分组已有饰品之后。分组还没有记录时从 0 开始。
     * @param userId 归属用户，平台关注时为 0
     * @param groupId 分组 ID
     * @return 下一个 sort_order
     */
    private int nextSortOrder(Long userId, Long groupId) {
        ItemMonitor last = itemMonitorMapper.selectOne(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getUserId, userId)
                .eq(ItemMonitor::getGroupId, groupId)
                .orderByDesc(ItemMonitor::getSortOrder)
                .last("LIMIT 1"));
        if (last == null || last.getSortOrder() == null) {
            return 0;
        }
        return last.getSortOrder() + 1;
    }

    /**
     * 取得或创建平台关注分组。并发下唯一索引冲突时重新读取。
     * @return 平台分组
     */
    private ItemMonitorGroup ensurePlatformGroup() {
        ItemMonitorGroup existing = itemMonitorGroupMapper.selectOne(new LambdaQueryWrapper<ItemMonitorGroup>()
                .eq(ItemMonitorGroup::getUserId, ItemMonitor.PLATFORM_USER_ID)
                .eq(ItemMonitorGroup::getGroupName, ItemMonitor.PLATFORM_GROUP_NAME)
                .last("LIMIT 1"));
        if (existing != null) {
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        ItemMonitorGroup group = new ItemMonitorGroup();
        group.setUserId(ItemMonitor.PLATFORM_USER_ID);
        group.setGroupName(ItemMonitor.PLATFORM_GROUP_NAME);
        group.setSortOrder(0);
        group.setStatus(1);
        group.setCreateTime(now);
        group.setUpdateTime(now);
        try {
            itemMonitorGroupMapper.insert(group);
            return group;
        } catch (DuplicateKeyException ex) {
            ItemMonitorGroup again = itemMonitorGroupMapper.selectOne(new LambdaQueryWrapper<ItemMonitorGroup>()
                    .eq(ItemMonitorGroup::getUserId, ItemMonitor.PLATFORM_USER_ID)
                    .eq(ItemMonitorGroup::getGroupName, ItemMonitor.PLATFORM_GROUP_NAME)
                    .last("LIMIT 1"));
            if (again == null) {
                throw ex;
            }
            return again;
        }
    }

    /**
     * 平台关注只允许管理员调用。
     * @throws RuntimeException 当前登录用户不是管理员
     */
    private void requireAdmin() {
        if (!UserContext.isAdmin()) {
            throw new RuntimeException("无权限访问，需要管理员角色");
        }
    }
}
