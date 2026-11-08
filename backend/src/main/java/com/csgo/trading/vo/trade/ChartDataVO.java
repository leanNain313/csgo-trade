package com.csgo.trading.vo.trade;

import lombok.Data;
import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 折线图数据点视图对象。
 * <p>
 * 表示时间序列图表中的单个数据点（日期 + 数值），用于购入/卖出/盈亏
 * 趋势折线图及未实现盈亏日历等可视化组件。
 * </p>
 */
@Data
@Schema(description = "折线图数据点视图对象")
public class ChartDataVO {
    /** 日期字符串，格式如「2026-06-19」或「2026-06」 */
    @Schema(description = "日期字符串，格式如「2026-06-19」或「2026-06」")
    private String date;
    /** 该日期对应的统计数值（元） */
    @Schema(description = "该日期对应的统计数值（元）")
    private BigDecimal value;
}
