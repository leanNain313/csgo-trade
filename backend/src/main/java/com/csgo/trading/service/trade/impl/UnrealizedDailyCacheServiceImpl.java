package com.csgo.trading.service.trade.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.entity.trade.InventoryUnrealizedDaily;
import com.csgo.trading.mapper.trade.InventoryUnrealizedDailyMapper;
import com.csgo.trading.service.trade.UnrealizedDailyCacheService;
import com.csgo.trading.vo.system.CacheStatusVO;
import com.csgo.trading.vo.trade.UnrealizedCalendarVO;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 库存浮盈日历 Redis 缓存实现，按用户持久化 inventory_unrealized_daily 日表查询结果。
 * 键模式由 CacheKeys.unrealizedDaily(userId) 与 UNREALIZED_DAILY_PATTERN 管理；clear 批量驱逐全部用户键。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UnrealizedDailyCacheServiceImpl implements UnrealizedDailyCacheService {

    private final InventoryUnrealizedDailyMapper dailyMapper;
    private final RedisCacheService cacheService;

    /**
     * 遍历浮盈日表中所有 userId，逐用户 rebuildForUser 写入 Redis 持久化缓存。
     */
    @Override
    public void rebuildAll() {
        List<Long> userIds = dailyMapper.listUserIds();
        if (userIds.isEmpty()) {
            log.info("无浮盈日历记录，跳过缓存重建");
            return;
        }
        for (Long userId : userIds) {
            rebuildForUser(userId);
        }
        log.info("浮盈日历缓存重建完成，用户数: {}", userIds.size());
    }

    /**
     * 从数据库加载用户全部浮盈日记录，转换为日历 VO 并 setPersistent 至 Redis。
     * @param userId 用户 ID
     */
    @Override
    public void rebuildForUser(Long userId) {
        List<UnrealizedCalendarVO> calendar = loadFromDb(userId);
        cacheService.setPersistent(CacheKeys.unrealizedDaily(userId), calendar);
    }

    /**
     * 读 Redis 浮盈日历；缺失时 rebuild 后重读；可按 year 过滤日期前缀。
     * @param userId 用户 ID
     * @param year 年份过滤，可为空
     * @return 浮盈日历列表
     */
    @Override
    public List<UnrealizedCalendarVO> getCalendar(Long userId, String year) {
        List<UnrealizedCalendarVO> cached = cacheService.get(
                        CacheKeys.unrealizedDaily(userId),
                        new TypeReference<List<UnrealizedCalendarVO>>() {})
                .orElseGet(() -> {
                    rebuildForUser(userId);
                    return cacheService.get(
                                    CacheKeys.unrealizedDaily(userId),
                                    new TypeReference<List<UnrealizedCalendarVO>>() {})
                            .orElse(Collections.emptyList());
                });
        List<UnrealizedCalendarVO> normalized = cached.stream().map(this::repairCorruptMaxPnl).toList();
        if (year == null || year.isBlank()) {
            return normalized;
        }
        return normalized.stream()
                .filter(item -> item.getDate() != null && item.getDate().startsWith(year))
                .toList();
    }

    /**
     * 返回浮盈缓存运维状态（类型 unrealized、键模式、已加载标记）。
     * @return 单条缓存状态列表
     */
    @Override
    public List<CacheStatusVO> getCacheStatusList() {
        CacheStatusVO vo = new CacheStatusVO();
        vo.setCacheType("unrealized");
        vo.setCacheKey(CacheKeys.UNREALIZED_DAILY_PATTERN);
        vo.setLoaded(true);
        vo.setDescription("用户每日库存浮盈日历（按用户分 key 存储）");
        return List.of(vo);
    }

    /**
     * 调用 evictUnrealizedDailyCache 清空全部用户浮盈日历 Redis 键。
     * @return 含 message 的结果 Map
     */
    @Override
    public Map<String, Object> clear() {
        cacheService.evictUnrealizedDailyCache();
        Map<String, Object> result = new HashMap<>();
        result.put("message", "浮盈日历缓存已清空");
        return result;
    }

    /**
     * 从 inventory_unrealized_daily 表按用户、日期升序加载记录。
     * @param userId 用户 ID
     * @return 转换后的日历 VO 列表
     */
    private List<UnrealizedCalendarVO> loadFromDb(Long userId) {
        return dailyMapper.selectList(
                        new LambdaQueryWrapper<InventoryUnrealizedDaily>()
                                .eq(InventoryUnrealizedDaily::getUserId, userId)
                                .orderByAsc(InventoryUnrealizedDaily::getStatDate))
                .stream()
                .map(this::toVo)
                .collect(Collectors.toList());
    }

    /**
     * 日表实体转日历 VO：已日结展示 closingPnl，未日结展示 lastPnl。
     * @param record 浮盈日表实体
     * @return 日历视图
     */
    private UnrealizedCalendarVO toVo(InventoryUnrealizedDaily record) {
        UnrealizedCalendarVO vo = new UnrealizedCalendarVO();
        vo.setDate(record.getStatDate().toString());
        boolean settled = record.getSettled() != null && record.getSettled() == 1;
        vo.setSettled(settled);
        BigDecimal value = settled ? record.getClosingPnl() : record.getLastPnl();
        vo.setValue(value);
        vo.setMaxPnl(record.getMaxPnl());
        vo.setMinPnl(record.getMinPnl());
        return repairCorruptMaxPnl(vo);
    }

    /**
     * 修正 max_pnl 停在默认值 0、而当日浮盈实际为负的历史数据。
     */
    private UnrealizedCalendarVO repairCorruptMaxPnl(UnrealizedCalendarVO vo) {
        vo.setMaxPnl(InventoryUnrealizedDailyServiceImpl.resolveMaxPnl(vo.getMaxPnl(), vo.getMinPnl(), vo.getValue()));
        return vo;
    }
}
