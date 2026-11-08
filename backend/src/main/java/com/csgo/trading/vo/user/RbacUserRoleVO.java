package com.csgo.trading.vo.user;

import lombok.Data;

import java.util.List;

/**
 * 用户角色绑定详情，供管理端分配角色。
 */
@Data
public class RbacUserRoleVO {
    /** 用户 ID */
    private Long userId;
    /** 用户名 */
    private String username;
    /** 绑定的角色 ID */
    private List<Long> roleIds;
    /** 可分配角色 */
    private List<RbacRoleVO> roles;
}
