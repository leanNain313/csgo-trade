package com.csgo.trading.service.trade.impl;

import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.mapper.trade.TransactionMapper;
import com.csgo.trading.service.trade.DailyProfitCacheService;
import com.csgo.trading.vo.system.CacheStatusVO;
import com.csgo.trading.vo.trade.ChartDataVO;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 每日已实现盈亏日历 Redis 缓存实现，聚合用户全部 SELL 交易的按日盈亏。
 * 键由 CacheKeys.profitDaily(userId) 持久化；卖出饰品后 ItemService 触发单用户 rebuild。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyProfitCacheServiceImpl implements DailyProfitCacheService {

    private final TransactionMapper transactionMapper;
    private final RedisCacheService cacheService;

    /**
     * 遍历存在卖出记录的用户 ID，逐用户从交易表聚合盈亏图表数据并写入 Redis。
     */
    @Override
    public void rebuildAll() {
        List<Long> userIds = transactionMapper.listProfitUserIds();
        if (userIds.isEmpty()) {
            log.info("无卖出记录，跳过盈亏日历缓存");
            return;
        }
        for (Long userId : userIds) {
            rebuildForUser(userId);
        }
        log.info("盈亏日历缓存重建完成，用户数: {}", userIds.size());
    }

    /**
     * 查询用户全历史 profitChart 并 setPersistent 至 Redis。
     * @param userId 用户 ID
     */
    @Override
    public void rebuildForUser(Long userId) {
        List<ChartDataVO> chart = transactionMapper.getProfitChart(userId, null, null);
        cacheService.setPersistent(CacheKeys.profitDaily(userId), chart);
    }

    /**
     * 读 Redis 盈亏日历；缺失时 rebuild；可按 year 过滤。
     * @param userId 用户 ID
     * @param year 年份过滤，可为空
     * @return 按日盈亏图表数据
     */
    @Override
    public List<ChartDataVO> getProfitCalendar(Long userId, String year) {
        List<ChartDataVO> cached = cacheService.get(CacheKeys.profitDaily(userId), new TypeReference<List<ChartDataVO>>() {})
                .orElseGet(() -> {
                    rebuildForUser(userId);
                    return cacheService.get(CacheKeys.profitDaily(userId), new TypeReference<List<ChartDataVO>>() {})
                            .orElse(Collections.emptyList());
                });
        if (year == null || year.isBlank()) {
            return cached;
        }
        return cached.stream()
                .filter(item -> item.getDate() != null && item.getDate().startsWith(year))
                .toList();
    }

    /**
     * 返回盈亏缓存运维状态（类型 profit、键模式 PROFIT_DAILY_PATTERN）。
     * @return 单条缓存状态列表
     */
    @Override
    public List<CacheStatusVO> getCacheStatusList() {
        CacheStatusVO vo = new CacheStatusVO();
        vo.setCacheType("profit");
        vo.setCacheKey(CacheKeys.PROFIT_DAILY_PATTERN);
        vo.setLoaded(true);
        vo.setDescription("用户每日卖出盈亏（按用户分 key 存储）");
        return List.of(vo);
    }

    /**
     * 调用 evictProfitDailyCache 清空全部用户盈亏日历 Redis 键。
     * @return 含 message 的结果 Map
     */
    @Override
    public Map<String, Object> clear() {
        cacheService.evictProfitDailyCache();
        Map<String, Object> result = new HashMap<>();
        result.put("message", "盈亏日历缓存已清空");
        return result;
    }
}
