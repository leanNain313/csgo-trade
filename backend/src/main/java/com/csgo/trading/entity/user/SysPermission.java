package com.csgo.trading.entity.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * RBAC 权限点，对应表 {@code sys_permission}。
 * <p>
 * 一行代表一个可分配的权限码，例如 {@code member:plan:manage}。
 * 控制器方法通过 {@link com.csgo.trading.annotation.RequirePermission} 声明所需权限码，
 * 由 {@link com.csgo.trading.aspect.PermissionAspect} 统一校验。
 * </p>
 */
@Data
@TableName("sys_permission")
public class SysPermission {
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 权限码，唯一，如 member:plan:manage */
    private String permCode;
    /** 权限名称 */
    private String permName;
    /** 所属模块，界面分组用 */
    private String module;
    /** 模块内排序 */
    private Integer sortOrder;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
