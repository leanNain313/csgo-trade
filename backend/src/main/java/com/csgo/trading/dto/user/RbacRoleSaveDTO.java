package com.csgo.trading.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 新建或修改 RBAC 角色请求体。
 */
@Data
public class RbacRoleSaveDTO {
    /** 新角色编码；修改时忽略 */
    private String roleCode;
    /** 角色名称 */
    @NotBlank(message = "角色名称不能为空")
    @Size(max = 64, message = "角色名称不能超过 64 个字符")
    private String roleName;
    /** 说明 */
    @Size(max = 200, message = "角色说明不能超过 200 个字符")
    private String description;
    /** 1 启用，0 停用 */
    private Integer status;
    /** 排序 */
    private Integer sortOrder;
}
