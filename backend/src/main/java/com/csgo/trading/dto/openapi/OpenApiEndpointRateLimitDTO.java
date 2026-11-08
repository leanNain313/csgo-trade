package com.csgo.trading.dto.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改开放接口的限流规则。
 * <p>
 * 规则是每个令牌对该路径每分钟可调用的次数。保存后下一笔调用按新额度重建令牌桶。
 * </p>
 */
@Data
@Schema(description = "更新开放接口限流")
public class OpenApiEndpointRateLimitDTO {
    /** 开放接口唯一路径 */
    @Schema(description = "开放接口唯一路径", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "接口路径不能为空")
    @Size(max = 200, message = "接口路径过长")
    private String path;
    /** 每个令牌每分钟可调用次数，1 到 100000 */
    @Schema(description = "每个令牌每分钟可调用次数", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "限流次数不能为空")
    @Min(value = 1, message = "每分钟限流至少为 1")
    @Max(value = 100000, message = "每分钟限流不能超过 100000")
    private Integer rateLimitPerMinute;
}
