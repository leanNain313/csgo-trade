package com.csgo.trading.vo.market;

import lombok.Data;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 每日成交额查询结果视图。
 * <p>
 * 供大盘页成交额折线使用，日期与时间字段以字符串形式便于前端直接展示。
 * </p>
 */
@Data
@Schema(description = "每日成交额查询结果视图")
public class BroadMarketTurnoverVO {
    /** 统计日，格式 yyyy-MM-dd */
    @Schema(description = "统计日，格式 yyyy-MM-dd")
    private String date;
    /** 当日最新成交额 */
    @Schema(description = "当日最新成交额")
    private BigDecimal turnover;
    /** 当日首次观测成交额 */
    @Schema(description = "当日首次观测成交额")
    private BigDecimal firstTurnover;
    /** 成交额增量 */
    @Schema(description = "成交额增量")
    private BigDecimal turnoverDelta;
    /** 成交量 */
    @Schema(description = "成交量")
    private Long tradeNum;
    /** 新增量 */
    @Schema(description = "新增量")
    private Long addNum;
    /** 新增估值额 */
    @Schema(description = "新增估值额")
    private BigDecimal addValuation;
    /** 首次观测时间字符串 */
    @Schema(description = "首次观测时间字符串")
    private String firstObservedAt;
    /** 最近观测时间字符串 */
    @Schema(description = "最近观测时间字符串")
    private String lastObservedAt;
    /** 当日快照次数 */
    @Schema(description = "当日快照次数")
    private Integer snapshotCount;
}
