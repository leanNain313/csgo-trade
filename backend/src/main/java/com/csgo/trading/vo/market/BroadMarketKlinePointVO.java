package com.csgo.trading.vo.market;

import lombok.Data;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 前端 K 线蜡烛图单点视图。
 * <p>
 * 由 {@code BroadMarketKlineMapper#selectPoints} 查询映射，字段名对齐 KLineChart 蜡烛图约定。
 * </p>
 */
@Data
@Schema(description = "前端 K 线蜡烛图单点视图")
public class BroadMarketKlinePointVO {
    /** 点时间（毫秒时间戳） */
    @Schema(description = "点时间（毫秒时间戳）")
    private Long time;
    /** 开盘价 */
    @Schema(description = "开盘价")
    private BigDecimal open;
    /** 收盘价 */
    @Schema(description = "收盘价")
    private BigDecimal close;
    /** 最高价 */
    @Schema(description = "最高价")
    private BigDecimal high;
    /** 最低价 */
    @Schema(description = "最低价")
    private BigDecimal low;
    /** 成交量，可空 */
    @Schema(description = "成交量，可空")
    private Long volume;
    /** 成交额，可空。SteamDT 返回，CSQAQ 为空 */
    @Schema(description = "成交额，可空")
    private BigDecimal turnover;
}
