package com.csgo.trading.dto.user;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 全量保存角色权限请求体。
 */
@Data
public class RbacRolePermissionSaveDTO {
    /** 角色 ID */
    @NotNull(message = "角色不能为空")
    private Long roleId;
    /** 权限点 ID */
    private List<Long> permIds;
}
