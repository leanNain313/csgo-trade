package com.csgo.trading.service.trade;

import com.csgo.trading.vo.trade.ChartDataVO;
import com.csgo.trading.vo.trade.StatisticsVO;
import com.csgo.trading.vo.trade.UnrealizedCalendarVO;

import java.util.List;

/**
 * 饰品交易统计与图表服务接口，聚合当前用户的购入、卖出、已实现盈亏及库存估值。
 * 为仪表盘提供汇总指标、按日图表及盈亏日历、浮盈日历等 CSGO 交易分析视图。
 */
public interface StatisticsService {
    /**
     * 获取饰品交易统计汇总及图表数据，支持按日期范围过滤已实现盈亏相关指标。
     * 汇总总购入、总卖出、总已实现盈亏、当前库存估值及盈亏率；附带购入/卖出/盈亏折线图及按类型盈亏分布。
     * @param startDate 统计起始日期（yyyy-MM-dd），为空则统计全部历史
     * @param endDate 统计结束日期（yyyy-MM-dd），为空则统计至当前
     * @return 统计视图，含汇总数字与多组图表数据
     */
    StatisticsVO getStatistics(String startDate, String endDate);

    /**
     * 获取当前用户指定年份的每日已实现盈亏日历数据，用于盈亏热力图展示。
     * 数据来源于 DailyProfitCacheService 的 Redis 持久化缓存，按卖出日聚合盈亏。
     * @param year 年份字符串，如 "2025"；为空则返回全部年份数据
     * @return 按日图表数据列表，每项含日期与当日已实现盈亏金额
     */
    List<ChartDataVO> getProfitCalendar(String year);

    /**
     * 获取当前用户指定年份的每日库存浮盈日历数据，用于未实现盈亏热力图。
     * 数据来源于 InventoryUnrealizedDaily 日表及 UnrealizedDailyCacheService 缓存。
     * @param year 年份字符串，如 "2025"；为空则返回全部年份数据
     * @return 浮盈日历视图列表，含日期、当日浮盈、是否已日结及日内最高/最低浮盈
     */
    List<UnrealizedCalendarVO> getUnrealizedCalendar(String year);
}
