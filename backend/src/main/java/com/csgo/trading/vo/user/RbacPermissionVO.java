package com.csgo.trading.vo.user;

import lombok.Data;

/**
 * RBAC 权限点视图。
 */
@Data
public class RbacPermissionVO {
    /** 权限 ID */
    private Long id;
    /** 权限码 */
    private String permCode;
    /** 权限名称 */
    private String permName;
    /** 所属模块 */
    private String module;
    /** 模块内排序 */
    private Integer sortOrder;
}
