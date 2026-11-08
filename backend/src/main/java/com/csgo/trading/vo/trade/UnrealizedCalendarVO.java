package com.csgo.trading.vo.trade;

import lombok.Data;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 未实现盈亏日历单元格视图对象。
 * <p>
 * 表示日历热力图中某一天的未实现盈亏快照数据，来源于
 * {@link com.csgo.trading.entity.trade.InventoryUnrealizedDaily} 的日汇总记录。
 * </p>
 */
@Data
@Schema(description = "未实现盈亏日历单元格视图对象")
public class UnrealizedCalendarVO {
    /** 日期字符串，格式如「2026-06-19」 */
    @Schema(description = "日期字符串，格式如「2026-06-19」")
    private String date;
    /** 当日收盘未实现盈亏（元），作为日历格子的主展示值 */
    @Schema(description = "当日收盘未实现盈亏（元），作为日历格子的主展示值")
    private BigDecimal value;
    /** 当日内未实现盈亏最大值（元） */
    @Schema(description = "当日内未实现盈亏最大值（元）")
    private BigDecimal maxPnl;
    /** 当日内未实现盈亏最小值（元） */
    @Schema(description = "当日内未实现盈亏最小值（元）")
    private BigDecimal minPnl;
    /** 当日数据是否已日结固化 */
    @Schema(description = "当日数据是否已日结固化")
    private Boolean settled;
}
