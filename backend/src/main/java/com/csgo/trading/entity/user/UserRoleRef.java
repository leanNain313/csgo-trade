package com.csgo.trading.entity.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户与角色的关联，对应表 {@code user_role}。
 * <p>
 * 与旧版 {@code user.role} 单角色字段并存：user_role 是 RBAC 的数据来源，
 * {@code user.role} 保留为主角色（ADMIN 优先），用于兼容既有按角色过滤的查询。
 * </p>
 */
@Data
@TableName("user_role")
public class UserRoleRef {
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 用户 ID */
    private Long userId;
    /** 角色 ID */
    private Long roleId;
    /** 创建时间 */
    private LocalDateTime createTime;
}
