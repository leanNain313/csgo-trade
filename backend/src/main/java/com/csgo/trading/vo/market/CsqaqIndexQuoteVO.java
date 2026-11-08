package com.csgo.trading.vo.market;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 大盘指数实时行情视图。当前数据来自 SteamDT 开放平台 {@code /open/cs2/broad/v1/index}。
 * <p>
 * 嵌套在 {@link BroadMarketOverviewVO#getCsqaqIndex()} 中返回给前端。
 * </p>
 */
@Data
@Schema(description = "大盘指数实时行情视图")
public class CsqaqIndexQuoteVO {
    /** 指数名称，如「饰品指数」 */
    @Schema(description = "指数名称，如「饰品指数」")
    private String name;
    /** 当前指数 */
    @Schema(description = "当前指数")
    private BigDecimal now;
    /** 今日变动点数 */
    @Schema(description = "今日变动点数")
    private BigDecimal amplitude;
    /** 指数今日变动率（CSQAQ 一般为百分数数值，如 -0.22 表示 -0.22%，不是比例） */
    @Schema(description = "指数今日变动率（CSQAQ 一般为百分数数值，如 -0.22 表示 -0.22%，不是比例）")
    private BigDecimal rate;
    /** 今日最高 */
    @Schema(description = "今日最高")
    private BigDecimal todayHigh;
    /** 今日最低 */
    @Schema(description = "今日最低")
    private BigDecimal todayLow;
    /** 连涨/跌天数：正=涨，负=跌 */
    @Schema(description = "连涨/跌天数：正=涨，负=跌")
    private Integer consecutiveDays;
    /** 本地拉取时间 */
    @Schema(description = "本地拉取时间")
    private LocalDateTime updatedAt;
}
