package com.csgo.trading.service.trade;

import com.csgo.trading.vo.trade.UnrealizedCalendarVO;

import java.util.List;

/**
 * 库存未实现盈亏（浮盈）日采样与结算服务接口。
 * 定时任务周期性采样用户持仓相对购入价的市价差额，每日零点将昨日浮盈固化为日结数据，支撑浮盈日历分析。
 */
public interface InventoryUnrealizedDailyService {

    /**
     * 为所有有库存的用户采样当日库存浮盈，由定时任务每 30 分钟触发。
     * 读取与饰品监控、库存列表共用的 10 分钟市价缓存，缺失时回源，再按用户汇总未售出饰品的浮盈并写入日表。
     * @return 成功采样的用户数量；无库存用户时返回 0
     */
    int sampleAll();

    /**
     * 每日零点结算昨日所有用户的库存浮盈记录，将 lastPnl 固化为 closingPnl 并标记已日结。
     * 结算后触发受影响用户的浮盈日历 Redis 缓存重建。
     * @return 本次日结的记录条数
     */
    int settleAll();

    /**
     * 查询指定用户指定年份的库存浮盈日历数据，供统计页或缓存层调用。
     * @param userId 用户唯一标识
     * @param year 年份字符串，如 "2025"；为空则返回全部年份
     * @return 浮盈日历视图列表
     */
    List<UnrealizedCalendarVO> getCalendar(Long userId, String year);
}
