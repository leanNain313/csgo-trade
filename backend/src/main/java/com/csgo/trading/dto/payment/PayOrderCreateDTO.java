package com.csgo.trading.dto.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 会员档位支付下单请求。金额由服务端按档位价格计算，请求里不传金额。
 */
@Data
@Schema(description = "会员档位支付下单请求")
public class PayOrderCreateDTO {
    /** 目标会员等级，只允许 PLUS / PRO */
    @NotBlank(message = "请选择会员档位")
    @Schema(description = "目标会员等级，只允许 PLUS / PRO")
    private String level;
    /** 购买月数，默认 1 */
    @Min(value = 1, message = "购买月数至少为 1")
    @Max(value = 12, message = "购买月数最多为 12")
    @Schema(description = "购买月数，默认 1")
    private Integer months;
}
