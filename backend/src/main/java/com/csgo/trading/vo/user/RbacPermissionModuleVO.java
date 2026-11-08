package com.csgo.trading.vo.user;

import lombok.Data;

import java.util.List;

/**
 * 按模块分组的权限点，供角色权限界面渲染分组勾选。
 */
@Data
public class RbacPermissionModuleVO {
    /** 模块名称 */
    private String module;
    /** 模块内权限点 */
    private List<RbacPermissionVO> permissions;
}
