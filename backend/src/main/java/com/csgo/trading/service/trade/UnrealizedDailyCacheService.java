package com.csgo.trading.service.trade;

import com.csgo.trading.vo.system.CacheStatusVO;
import com.csgo.trading.vo.trade.UnrealizedCalendarVO;

import java.util.List;
import java.util.Map;

/**
 * 库存浮盈日历 Redis 缓存服务接口。
 * 将 inventory_unrealized_daily 日表数据按用户维度持久化到 Redis，加速浮盈热力图查询，避免每次直查数据库。
 */
public interface UnrealizedDailyCacheService {

    /**
     * 为所有存在浮盈日表记录的用户重建 Redis 浮盈日历缓存。
     * 由管理任务或目录变更后批量触发，逐用户从数据库加载并写入持久化键。
     */
    void rebuildAll();

    /**
     * 为单个用户从数据库加载浮盈日表并写入 Redis 持久化缓存。
     * 每次采样或日结后针对该用户调用，键格式由 CacheKeys.unrealizedDaily(userId) 决定。
     * @param userId 用户唯一标识
     */
    void rebuildForUser(Long userId);

    /**
     * 获取用户库存浮盈日历，优先读 Redis；缓存缺失时自动触发 rebuildForUser 回填。
     * 可按年份过滤返回子集，用于前端年度浮盈热力图。
     * @param userId 用户唯一标识
     * @param year 年份字符串，如 "2025"；为空或空白则返回全部日期
     * @return 浮盈日历视图列表；缓存与库均无数据时返回空列表
     */
    List<UnrealizedCalendarVO> getCalendar(Long userId, String year);

    /**
     * 返回浮盈日历缓存的运维状态摘要，供管理后台缓存监控页展示。
     * @return 缓存状态视图列表，描述键模式、是否已加载及业务说明
     */
    List<CacheStatusVO> getCacheStatusList();

    /**
     * 清空全部用户的浮盈日历 Redis 缓存（按 UNREALIZED_DAILY_PATTERN 批量驱逐）。
     * 下次查询时将按需从数据库重建。
     * @return 含 message 字段的操作结果 Map
     */
    Map<String, Object> clear();
}
