package com.csgo.trading.dto.trade;

import lombok.Data;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 单件饰品购入请求 DTO。
 * <p>
 * 封装用户录入一次 CSGO 饰品购入操作所需的全部信息，包括饰品标识、
 * 分类、计数类型、磨损等级、购入价格与时间。提交后系统创建
 * {@link com.csgo.trading.entity.trade.Item} 库存记录及 BUY 类型交易流水。
 * </p>
 */

@Data

@Schema(description = "单件饰品购入请求 DTO")
public class ItemPurchaseDTO {

    /** CSQAQ 平台饰品 ID，用于关联市场目录并自动回填名称等信息 */
    @Schema(description = "CSQAQ 平台饰品 ID，用于关联市场目录并自动回填名称等信息", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "CSQAQ饰品ID不能为空")
    private Integer goodId;
    /** 兼容旧请求。购入时的分类以目录饰品已关联的二级分类为准，此字段可空 */
    @Schema(description = "兼容旧请求，可空。实际写入库存的二级分类取自目录关联")
    private Long categoryL2Id;
    /** 饰品名称（兼容旧字段，新流程由 goodId 自动回填，可不传） */
    @Schema(description = "饰品名称（兼容旧字段，新流程由 goodId 自动回填，可不传）")
    private String itemName;
    /** 旧版饰品类型 ID（兼容旧字段，新流程可不传） */
    @Schema(description = "旧版饰品类型 ID（兼容旧字段，新流程可不传）")
    private Long itemTypeId;
    /** 计数类型，如「普通」或「StatTrak」 */
    @Schema(description = "计数类型，如「普通」或「StatTrak」", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "计数类型不能为空")
    private String counterType;
    /** 磨损等级，如「崭新出厂」「久经沙场」 */
    @Schema(description = "磨损等级，如「崭新出厂」「久经沙场」", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "磨损程度不能为空")
    private String wearLevel;
    /** 购入成交价格（元） */
    @Schema(description = "购入成交价格（元）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "购入价格不能为空")
    @DecimalMin(value = "0.01", message = "购入价格必须大于0")
    private BigDecimal price;
    /** 实际购入时间 */
    @Schema(description = "实际购入时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "购入时间不能为空")
    private LocalDateTime transactionTime;
}
