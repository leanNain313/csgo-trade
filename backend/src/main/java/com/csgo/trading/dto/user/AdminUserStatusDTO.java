package com.csgo.trading.dto.user;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员修改用户启停状态。
 */
@Data
@Schema(description = "管理员修改用户启停状态")
public class AdminUserStatusDTO {
    /** 1=启用，0=禁用 */
    @Schema(description = "1=启用，0=禁用", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "状态不能为空")
    private Integer status;
}
