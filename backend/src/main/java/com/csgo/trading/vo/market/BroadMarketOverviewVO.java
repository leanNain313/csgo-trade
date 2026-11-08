package com.csgo.trading.vo.market;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 大盘最新指数与成交额概览视图。
 * <p>
 * 聚合 SteamDT 最新快照、昨日成交对比及开放平台大盘指数，供大盘页与宣传页展示。
 * </p>
 */
@Data
@Schema(description = "大盘最新指数与成交额概览视图")
public class BroadMarketOverviewVO {
    /** SteamDT 大盘指数 */
    @Schema(description = "SteamDT 大盘指数")
    private BigDecimal broadMarketIndex;
    /** 相对昨日点数差 */
    @Schema(description = "相对昨日点数差")
    private BigDecimal diffYesterday;
    /** 相对昨日涨跌幅 */
    @Schema(description = "相对昨日涨跌幅")
    private BigDecimal diffYesterdayRatio;
    /** 今日成交额 */
    @Schema(description = "今日成交额")
    private BigDecimal todayTurnover;
    /** 今日成交量 */
    @Schema(description = "今日成交量")
    private Long todayTradeNum;
    /** 今日新增量 */
    @Schema(description = "今日新增量")
    private Long todayAddNum;
    /** 今日新增估值额 */
    @Schema(description = "今日新增估值额")
    private BigDecimal todayAddValuation;
    /** 今日成交额环比 */
    @Schema(description = "今日成交额环比")
    private BigDecimal todayTradeAmountRatio;
    /** 今日成交量环比 */
    @Schema(description = "今日成交量环比")
    private BigDecimal todayTradeVolumeRatio;
    /** 今日新增量环比 */
    @Schema(description = "今日新增量环比")
    private BigDecimal todayAddNumRatio;
    /** 今日新增额环比 */
    @Schema(description = "今日新增额环比")
    private BigDecimal todayAddAmountRatio;
    /** 昨日成交额（来自 daily_turnover） */
    @Schema(description = "昨日成交额（来自 daily_turnover）")
    private BigDecimal yesterdayTurnover;
    /** 昨日成交量 */
    @Schema(description = "昨日成交量")
    private Long yesterdayTradeNum;
    /** 昨日新增量 */
    @Schema(description = "昨日新增量")
    private Long yesterdayAddNum;
    /** 昨日新增估值额 */
    @Schema(description = "昨日新增估值额")
    private BigDecimal yesterdayAddValuation;
    /** SteamDT 开放平台大盘指数行情，字段沿用指数卡片结构 */
    @Schema(description = "SteamDT 开放平台大盘指数行情，字段沿用指数卡片结构")
    private CsqaqIndexQuoteVO csqaqIndex;
    /** 本地观测时间 */
    @Schema(description = "本地观测时间")
    private LocalDateTime observedAt;
    /** 上游更新时间戳 */
    @Schema(description = "上游更新时间戳")
    private Long upstreamUpdateTime;
    /** 涨跌类型 */
    @Schema(description = "涨跌类型")
    private String riseFallType;
    /** 连续涨跌天数 */
    @Schema(description = "连续涨跌天数")
    private Integer riseFallDays;
    /** 表现分 */
    @Schema(description = "表现分")
    private Integer performanceScore;
}
