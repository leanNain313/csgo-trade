package com.csgo.trading.dto.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 开放或关闭一个开放接口。
 * <p>
 * 用路径定位，不使用数字主键。{@code status} 只接受 {@code OPEN} 与 {@code CLOSED}。
 * </p>
 */
@Data
@Schema(description = "更新开放接口开放状态")
public class OpenApiEndpointStatusDTO {
    /** 开放接口唯一路径 */
    @Schema(description = "开放接口唯一路径", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "接口路径不能为空")
    @Size(max = 200, message = "接口路径过长")
    private String path;
    /** OPEN 或 CLOSED */
    @Schema(description = "OPEN 开放 / CLOSED 关闭", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "状态不能为空")
    @Size(max = 16, message = "状态过长")
    private String status;
}
