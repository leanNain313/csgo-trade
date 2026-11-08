package com.csgo.trading.vo.trade;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 交易流水视图对象。
 * <p>
 * 聚合 {@link com.csgo.trading.entity.trade.TransactionRecord} 与关联饰品信息，
 * 用于交易历史列表展示，包含饰品名称、分类、计数类型及盈亏数据。
 * </p>
 */
@Data
@Schema(description = "交易流水视图对象")
public class TransactionVO {
    /** 交易记录 ID */
    @Schema(description = "交易记录 ID")
    private Long id;
    /** 关联饰品 ID */
    @Schema(description = "关联饰品 ID")
    private Long itemId;
    /** 饰品显示名称 */
    @Schema(description = "饰品显示名称")
    private String itemName;
    /** 饰品类型名称（旧版分类） */
    @Schema(description = "饰品类型名称（旧版分类）")
    private String typeName;
    /** 计数类型，如「普通」「StatTrak」 */
    @Schema(description = "计数类型，如「普通」「StatTrak」")
    private String counterType;
    /** 磨损等级 */
    @Schema(description = "磨损等级")
    private String wearLevel;
    /** 交易类型：BUY（购入）或 SELL（卖出） */
    @Schema(description = "交易类型：BUY（购入）或 SELL（卖出）")
    private String transactionType;
    /** 成交价格（元） */
    @Schema(description = "成交价格（元）")
    private BigDecimal price;
    /** 实际成交时间 */
    @Schema(description = "实际成交时间")
    private LocalDateTime transactionTime;
    /** 平台服务费率（百分比），仅卖出记录有值 */
    @Schema(description = "平台服务费率（百分比），仅卖出记录有值")
    private BigDecimal platformFeeRate;
    /** 已实现盈亏（元），仅卖出记录有值 */
    @Schema(description = "已实现盈亏（元），仅卖出记录有值")
    private BigDecimal profit;
    /** 已实现收益率（百分比），仅卖出记录有值 */
    @Schema(description = "已实现收益率（百分比），仅卖出记录有值")
    private BigDecimal profitRate;
}
