package com.csgo.trading.dto.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 管理员发起退款请求。金额为空表示退可退余额。
 */
@Data
@Schema(description = "管理员退款申请")
public class PayRefundApplyDTO {
    /** 商户订单号 */
    @NotBlank(message = "请指定订单号")
    @Schema(description = "商户订单号")
    private String orderNo;
    /** 退款金额，为空表示可退余额 */
    @Schema(description = "退款金额，为空表示可退余额")
    private BigDecimal amount;
    /** 退款原因 */
    @Schema(description = "退款原因")
    private String reason;
}
