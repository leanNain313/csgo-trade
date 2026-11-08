package com.csgo.trading.dto.trade;

import lombok.Data;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 交易记录修改请求 DTO。
 * <p>
 * 允许用户修正已录入的购入或卖出交易的价格、时间及平台费率，
 * 修改后系统会重新计算卖出记录的已实现盈亏与收益率。
 * </p>
 */
@Data
@Schema(description = "交易记录修改请求 DTO")
public class TransactionUpdateDTO {
    /** 待修改的交易记录 ID，关联 {@link com.csgo.trading.entity.trade.TransactionRecord#id} */
    @Schema(description = "待修改的交易记录 ID，关联 id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "交易记录ID不能为空")
    private Long id;
    /** 修正后的成交价格（元） */
    @Schema(description = "修正后的成交价格（元）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "交易价格不能为空")
    @DecimalMin(value = "0.01", message = "交易价格必须大于0")
    private BigDecimal price;
    /** 修正后的实际成交时间 */
    @Schema(description = "修正后的实际成交时间", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "交易时间不能为空")
    private LocalDateTime transactionTime;
    /** 平台服务费率（百分比），仅卖出（SELL）记录需要填写 */
    @Schema(description = "平台服务费率（百分比），仅卖出（SELL）记录需要填写")
    private BigDecimal platformFeeRate;
}
