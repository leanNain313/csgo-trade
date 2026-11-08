package com.csgo.trading.dto.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 启用或停用开放平台令牌。
 * <p>
 * {@code status} 只接受 {@code ENABLED} 与 {@code DISABLED}。
 * </p>
 */
@Data
@Schema(description = "更新开放平台令牌状态")
public class OpenApiTokenStatusDTO {
    /** ENABLED 或 DISABLED */
    @Schema(description = "ENABLED 或 DISABLED", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "状态不能为空")
    private String status;
}
