package com.csgo.trading.dto.trade;

import lombok.Data;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 单件饰品卖出请求 DTO。
 * <p>
 * 封装用户录入一次 CSGO 饰品卖出操作所需的信息。提交后系统创建 SELL 类型
 * 交易流水，计算已实现盈亏，并将对应 {@link com.csgo.trading.entity.trade.Item}
 * 标记为已售。
 * </p>
 */
@Data
@Schema(description = "单件饰品卖出请求 DTO")
public class ItemSellDTO {
    /** 待卖出饰品的库存 ID，关联 {@link com.csgo.trading.entity.trade.Item#id} */
    @Schema(description = "待卖出饰品的库存 ID，关联 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "饰品ID不能为空")
    private Long itemId;
    /** 卖出成交价格（元） */
    @Schema(description = "卖出成交价格（元）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "卖出价格不能为空")
    @DecimalMin(value = "0.01", message = "卖出价格必须大于0")
    private BigDecimal price;
    /** 实际卖出时间 */
    @Schema(description = "实际卖出时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "卖出时间不能为空")
    private LocalDateTime transactionTime;
    /** 交易平台收取的服务费率（百分比），如 2.5 表示 2.5%，用于计算净收益 */
    @Schema(description = "交易平台收取的服务费率（百分比），如 2.5 表示 2.5%，用于计算净收益", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "平台服务费率不能为空")
    @DecimalMin(value = "0", message = "平台服务费率不能为负")
    @DecimalMax(value = "100", message = "平台服务费率不能超过100")
    private BigDecimal platformFeeRate;
}
