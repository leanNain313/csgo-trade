package com.csgo.trading.entity.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * RBAC 角色，对应表 {@code sys_role}。
 * <p>
 * 角色是权限的集合。内置 ADMIN / USER 两种角色不允许删除，管理员可在「角色权限」界面
 * 调整角色拥有哪些权限点。用户与角色多对多，见 {@link UserRoleRef}。
 * </p>
 */
@Data
@TableName("sys_role")
public class SysRole {
    /** 管理员角色编码 */
    public static final String ADMIN = "ADMIN";
    /** 普通用户角色编码 */
    public static final String USER = "USER";

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 角色编码，唯一，如 ADMIN、USER */
    private String roleCode;
    /** 角色名称 */
    private String roleName;
    /** 角色说明 */
    private String description;
    /** 1 内置角色，不允许删除 */
    private Integer builtin;
    /** 1 启用，0 停用 */
    private Integer status;
    /** 排序，小的在前 */
    private Integer sortOrder;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
