package com.csgo.trading.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员修改用户角色。
 */
@Data
@Schema(description = "管理员修改用户角色")
public class AdminUserRoleDTO {
    /** 角色，USER 或 ADMIN */
    @Schema(description = "角色，USER 或 ADMIN", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "角色不能为空")
    private String role;
}
