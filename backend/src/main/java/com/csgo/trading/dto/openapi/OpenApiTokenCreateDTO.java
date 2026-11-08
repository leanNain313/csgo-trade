package com.csgo.trading.dto.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建开放平台令牌的请求体。
 * <p>
 * 管理员填写调用方名称和可选备注。明文令牌由服务端生成，不从客户端传入。
 * {@code allowAllIp} 为空时按仅白名单处理。
 * </p>
 */
@Data
@Schema(description = "创建开放平台令牌")
public class OpenApiTokenCreateDTO {
    /** 调用方名称 */
    @Schema(description = "调用方名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "调用方名称不能为空")
    @Size(max = 64, message = "调用方名称不能超过 64 个字符")
    private String name;
    /** 备注，可空 */
    @Schema(description = "备注")
    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String remark;
    /** 1 全 IP 开放，0 仅白名单；可空，空则按 0 */
    @Schema(description = "1 全 IP 开放，0 仅白名单")
    @Min(value = 0, message = "全 IP 开放只能是 0 或 1")
    @Max(value = 1, message = "全 IP 开放只能是 0 或 1")
    private Integer allowAllIp;
}
