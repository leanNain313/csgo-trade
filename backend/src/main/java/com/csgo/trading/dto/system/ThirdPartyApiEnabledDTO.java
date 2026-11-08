package com.csgo.trading.dto.system;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 单个第三方接口探活开关。
 * 监控页用它开启或关闭定时探活与手动测试。
 */
@Data
@Schema(description = "单个第三方接口探活开关")
public class ThirdPartyApiEnabledDTO {
    /** true 开启探活，false 关闭。 */
    @Schema(description = "true 开启探活，false 关闭", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "enabled 不能为空")
    private Boolean enabled;
}
