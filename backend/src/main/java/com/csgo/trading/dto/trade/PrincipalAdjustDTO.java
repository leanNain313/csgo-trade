package com.csgo.trading.dto.trade;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 个人中心调整本金的请求体。
 * <p>
 * 增加和减少都传正数金额，方向由 {@link #changeType} 区分。减少后本金不能为负，
 * 该限制在服务层校验，这里只保证入参格式。
 * </p>
 */
@Data
@Schema(description = "调整本金请求")
public class PrincipalAdjustDTO {
    /** 变动方向：ADD 增加，SUB 减少 */
    @Schema(description = "变动方向：ADD 增加，SUB 减少", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择增加或减少")
    @Pattern(regexp = "ADD|SUB", message = "变动类型只能是增加或减少")
    private String changeType;
    /** 变动金额，单位元，必须大于 0，最多两位小数 */
    @Schema(description = "变动金额，单位元，必须大于 0", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请输入金额")
    @DecimalMin(value = "0.01", message = "金额至少为 0.01")
    @Digits(integer = 12, fraction = 2, message = "金额最多两位小数")
    private BigDecimal amount;
    /** 备注，可空，最长 200 字 */
    @Schema(description = "备注，可空")
    @Size(max = 200, message = "备注不能超过 200 字")
    private String remark;
}
