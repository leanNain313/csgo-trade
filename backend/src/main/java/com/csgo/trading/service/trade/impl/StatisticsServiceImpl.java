package com.csgo.trading.service.trade.impl;

import com.csgo.trading.mapper.trade.TransactionMapper;
import com.csgo.trading.service.trade.DailyProfitCacheService;
import com.csgo.trading.service.trade.InventoryUnrealizedDailyService;
import com.csgo.trading.service.trade.StatisticsService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.trade.ChartDataVO;
import com.csgo.trading.vo.trade.StatisticsVO;
import com.csgo.trading.vo.trade.UnrealizedCalendarVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 饰品交易统计服务实现，聚合当前用户的购入、卖出、已实现盈亏与库存估值。
 * 盈亏日历与浮盈日历分别委托 DailyProfitCacheService 与 InventoryUnrealizedDailyService，自身无 Redis 写入。
 */
@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private final TransactionMapper transactionMapper;
    private final DailyProfitCacheService dailyProfitCacheService;
    private final InventoryUnrealizedDailyService inventoryUnrealizedDailyService;

    /**
     * 汇总当前用户饰品交易指标并组装多组图表数据，支持日期范围过滤已实现盈亏相关统计。
     * 总盈亏率 = 总已实现盈亏 / 总购入金额 × 100（购入为 0 时盈亏率为 0）。
     * @param startDate 统计起始日期，可为空
     * @param endDate 统计结束日期，可为空
     * @return 统计视图含汇总数字与购入/卖出/盈亏折线图、按类型盈亏分布
     */
    @Override
    public StatisticsVO getStatistics(String startDate, String endDate) {
        Long userId = UserContext.getUserId();
        StatisticsVO vo = new StatisticsVO();

        BigDecimal totalPurchase = transactionMapper.getTotalPurchase(userId, startDate, endDate);
        BigDecimal totalSell = transactionMapper.getTotalSell(userId, startDate, endDate);
        BigDecimal totalProfit = transactionMapper.getTotalProfit(userId, startDate, endDate);
        BigDecimal inventoryValue = transactionMapper.getInventoryValue(userId);

        vo.setTotalPurchase(totalPurchase);
        vo.setTotalSell(totalSell);
        vo.setTotalProfit(totalProfit);
        vo.setInventoryValue(inventoryValue);

        if (totalPurchase.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal totalProfitRate = totalProfit.divide(totalPurchase, 4, RoundingMode.HALF_UP)
                                                   .multiply(new BigDecimal("100"));
            vo.setTotalProfitRate(totalProfitRate);
        } else {
            vo.setTotalProfitRate(BigDecimal.ZERO);
        }

        vo.setPurchaseChart(transactionMapper.getPurchaseChart(userId, startDate, endDate));
        vo.setSellChart(transactionMapper.getSellChart(userId, startDate, endDate));
        vo.setProfitChart(transactionMapper.getProfitChart(userId, startDate, endDate));
        vo.setProfitByType(transactionMapper.getProfitByType(userId));

        return vo;
    }

    /**
     * 获取当前用户指定年份的每日已实现盈亏日历，数据来自 Redis 盈亏日历缓存。
     * @param year 年份字符串，可为空
     * @return 按日图表数据列表
     */
    @Override
    public List<ChartDataVO> getProfitCalendar(String year) {
        Long userId = UserContext.getUserId();
        return dailyProfitCacheService.getProfitCalendar(userId, year);
    }

    /**
     * 获取当前用户指定年份的库存浮盈日历，数据来自浮盈日表及 Redis 浮盈日历缓存。
     * @param year 年份字符串，可为空
     * @return 浮盈日历视图列表
     */
    @Override
    public List<UnrealizedCalendarVO> getUnrealizedCalendar(String year) {
        Long userId = UserContext.getUserId();
        return inventoryUnrealizedDailyService.getCalendar(userId, year);
    }
}
