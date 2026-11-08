package com.csgo.trading.service.trade;

import com.csgo.trading.vo.system.CacheStatusVO;
import com.csgo.trading.vo.trade.ChartDataVO;

import java.util.List;
import java.util.Map;

/**
 * 每日已实现盈亏日历 Redis 缓存服务接口。
 * 将用户卖出交易的按日盈亏聚合结果持久化到 Redis，加速盈亏热力图查询；卖出饰品后由 ItemService 触发单用户重建。
 */
public interface DailyProfitCacheService {
    /**
     * 为所有存在卖出记录的用户重建 Redis 盈亏日历缓存。
     * 从交易表按日聚合 SELL 盈亏，逐用户写入持久化键 profitDaily(userId)。
     */
    void rebuildAll();

    /**
     * 为单个用户从交易表聚合全部历史卖出盈亏并写入 Redis 持久化缓存。
     * 在 sellItem、batchSellItems 成功后调用，确保日历数据与最新卖出一致。
     * @param userId 用户唯一标识
     */
    void rebuildForUser(Long userId);

    /**
     * 获取用户每日已实现盈亏日历，优先读 Redis；缺失时自动 rebuildForUser 回填。
     * @param userId 用户唯一标识
     * @param year 年份字符串，如 "2025"；为空则返回全部日期
     * @return 按日图表数据列表，每项含日期与当日已实现盈亏金额
     */
    List<ChartDataVO> getProfitCalendar(Long userId, String year);

    /**
     * 返回盈亏日历缓存的运维状态摘要，供管理后台监控。
     * @return 缓存状态视图列表
     */
    List<CacheStatusVO> getCacheStatusList();

    /**
     * 清空全部用户的盈亏日历 Redis 缓存（按 PROFIT_DAILY_PATTERN 批量驱逐）。
     * @return 含 message 字段的操作结果 Map
     */
    Map<String, Object> clear();
}
