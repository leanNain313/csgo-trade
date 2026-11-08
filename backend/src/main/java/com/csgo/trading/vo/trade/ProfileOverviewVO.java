package com.csgo.trading.vo.trade;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 个人中心总览。
 * <p>
 * 本金是用户增减后的原始本金。剩余本金 = 本金 - 卖出净亏损 - 在库购入价。
 * 卖出净亏损 = 亏损单合计 - 盈利单合计，不小于 0。目前总金额 = 剩余本金 + 实时库存市值。
 * </p>
 */
@Data
@Schema(description = "个人中心总览")
public class ProfileOverviewVO {
    /** 原始本金，单位元 */
    @Schema(description = "原始本金，单位元")
    private BigDecimal principal;
    /** 剩余本金，单位元，等于本金减卖出净亏损再减在库购入价 */
    @Schema(description = "剩余本金，单位元")
    private BigDecimal remainingPrincipal;
    /** 目前总金额，单位元，等于剩余本金加实时库存市值 */
    @Schema(description = "目前总金额，单位元")
    private BigDecimal totalAmount;
    /** 卖出净亏损，单位元，等于亏损单合计减盈利单合计，小于 0 时为 0 */
    @Schema(description = "卖出净亏损，单位元")
    private BigDecimal loss;
    /** 已实现盈利，单位元，不参与剩余本金和目前总金额 */
    @Schema(description = "已实现盈利，单位元")
    private BigDecimal profit;
    /** 已卖出产生的亏损，单位元 */
    @Schema(description = "已实现亏损，单位元")
    private BigDecimal realizedLoss;
    /** 已卖出产生的盈利，单位元 */
    @Schema(description = "已实现盈利，单位元")
    private BigDecimal realizedProfit;
    /** 在库饰品市价低于购入价的差额合计，单位元 */
    @Schema(description = "浮动亏损，单位元")
    private BigDecimal floatingLoss;
    /** 在库饰品市价高于购入价的差额合计，单位元 */
    @Schema(description = "浮动盈利，单位元")
    private BigDecimal floatingProfit;
    /** 在库饰品购入价合计，单位元 */
    @Schema(description = "在库购入价合计，单位元")
    private BigDecimal inventoryCost;
    /** 在库饰品实时市值，单位元；没有市价的饰品按购入价计入，避免被估成 0 */
    @Schema(description = "在库饰品实时市值，单位元")
    private BigDecimal inventoryMarketValue;
    /** 在库饰品件数 */
    @Schema(description = "在库饰品件数")
    private Integer inventoryCount;
    /** 能取到市价并计入浮动盈亏的件数 */
    @Schema(description = "有市价的在库件数")
    private Integer pricedCount;
    /** 当前定时任务配置的采样周期，单位分钟 */
    @Schema(description = "采样周期，单位分钟")
    private Integer intervalMinutes;
    /** 采样周期的中文说明，如「上一小时」 */
    @Schema(description = "采样周期说明")
    private String compareLabel;
    /** 最近一轮采样时间，还没有采样时为空 */
    @Schema(description = "最近一轮采样时间")
    private LocalDateTime snapshotTime;
    /** 最近一轮里能和上一轮对比的涨跌消息 */
    @Schema(description = "饰品涨跌消息")
    private List<PriceChangeVO> priceChanges = new ArrayList<>();
    /** 最近的本金变动，按时间倒序，最多 10 条 */
    @Schema(description = "最近本金变动")
    private List<PrincipalLogVO> principalLogs = new ArrayList<>();
}
