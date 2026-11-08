package com.csgo.trading.vo.trade;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 交易统计概览视图对象。
 * <p>
 * 汇总用户在指定时间范围内的购入总额、卖出总额、已实现盈亏、
 * 当前库存估值，以及配套的折线图与饼图数据，用于首页仪表盘展示。
 * </p>
 */
@Data
@Schema(description = "交易统计概览视图对象")
public class StatisticsVO {
    /** 累计购入金额（元） */
    @Schema(description = "累计购入金额（元）")
    private BigDecimal totalPurchase;
    /** 累计卖出金额（元） */
    @Schema(description = "累计卖出金额（元）")
    private BigDecimal totalSell;
    /** 累计已实现盈亏（元） */
    @Schema(description = "累计已实现盈亏（元）")
    private BigDecimal totalProfit;
    /** 累计已实现收益率（百分比） */
    @Schema(description = "累计已实现收益率（百分比）")
    private BigDecimal totalProfitRate;
    /** 当前持有库存的估值总额（元），基于最新市价 */
    @Schema(description = "当前持有库存的估值总额（元），基于最新市价")
    private BigDecimal inventoryValue;
    /** 购入金额趋势折线图数据 */
    @Schema(description = "购入金额趋势折线图数据")
    private List<ChartDataVO> purchaseChart;
    /** 卖出金额趋势折线图数据 */
    @Schema(description = "卖出金额趋势折线图数据")
    private List<ChartDataVO> sellChart;
    /** 盈亏趋势折线图数据 */
    @Schema(description = "盈亏趋势折线图数据")
    private List<ChartDataVO> profitChart;
    /** 按饰品类型分组的盈亏占比饼图数据 */
    @Schema(description = "按饰品类型分组的盈亏占比饼图数据")
    private List<PieDataVO> profitByType;
}
