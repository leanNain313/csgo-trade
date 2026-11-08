package com.csgo.trading.vo.trade;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 已卖出交易拆开后的亏损与盈利。
 * <p>
 * 只统计卖出流水里 {@code profit} 为负的绝对值和为正的合计，供个人中心把「亏损」「盈利」
 * 分开代入本金公式。不作为独立接口返回。
 * </p>
 */
@Data
@Schema(description = "已实现盈亏拆分")
public class RealizedPnlSplitVO {
    /** 已实现亏损，单位元，由负的卖出盈亏取绝对值后相加 */
    @Schema(description = "已实现亏损，单位元")
    private BigDecimal realizedLoss;
    /** 已实现盈利，单位元，卖出盈亏为正的合计 */
    @Schema(description = "已实现盈利，单位元")
    private BigDecimal realizedProfit;
}
