package com.csgo.trading.vo.user;

import lombok.Data;

/**
 * RBAC 角色视图。
 */
@Data
public class RbacRoleVO {
    /** 角色 ID */
    private Long id;
    /** 角色编码 */
    private String roleCode;
    /** 角色名称 */
    private String roleName;
    /** 说明 */
    private String description;
    /** 1 内置角色 */
    private Integer builtin;
    /** 1 启用，0 停用 */
    private Integer status;
    /** 排序 */
    private Integer sortOrder;
    /** 关联权限数 */
    private Long permissionCount;
    /** 关联用户数 */
    private Long userCount;
}
