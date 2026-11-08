package com.csgo.trading.entity.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色与权限的关联，对应表 {@code sys_role_permission}。
 */
@Data
@TableName("sys_role_permission")
public class SysRolePermission {
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 角色 ID */
    private Long roleId;
    /** 权限 ID */
    private Long permId;
    /** 创建时间 */
    private LocalDateTime createTime;
}
