package com.csgo.trading.dto.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 切换令牌是否对全部 IP 开放。
 * <p>
 * {@code 1} 跳过白名单；{@code 0} 恢复为只允许该令牌已登记的 IP。已有白名单记录不会被删除。
 * </p>
 */
@Data
@Schema(description = "设置令牌是否全 IP 开放")
public class OpenApiTokenAllowAllIpDTO {
    /** 1 全 IP 开放，0 仅白名单 */
    @Schema(description = "1 全 IP 开放，0 仅白名单", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请指定是否全 IP 开放")
    @Min(value = 0, message = "全 IP 开放只能是 0 或 1")
    @Max(value = 1, message = "全 IP 开放只能是 0 或 1")
    private Integer allowAllIp;
}
