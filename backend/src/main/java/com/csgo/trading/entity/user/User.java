package com.csgo.trading.entity.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 系统用户实体，对应数据库表 {@code user}。
 * <p>
 * 表示 CSGO 饰品交易记账系统中的注册用户，用于登录鉴权、数据隔离与权限控制。
 * 每位用户拥有独立的库存、交易记录与统计视图，管理员角色可访问全局管理功能。
 * </p>
 */
@Data
@TableName("user")
public class User {
    /** 用户主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 登录用户名，系统内唯一 */
    private String username;
    /** 登录密码（存储加密后的密文） */
    private String password;
    /** 用户邮箱，用于注册验证与密码重置 */
    private String email;
    /** 用户角色，如 USER（普通用户）、ADMIN（管理员）；RBAC 多角色以 user_role 为准，本字段为主角色 */
    private String role;
    /** 会员等级：FREE / PLUS / PRO */
    private String memberLevel;
    /** 会员到期时间，NULL 表示非付费会员 */
    private LocalDateTime memberExpireTime;
    /** 账号状态：1=启用，0=禁用 */
    private Integer status;
    /** 账号创建时间 */
    private LocalDateTime createTime;
    /** 账号信息最后更新时间 */
    private LocalDateTime updateTime;
}
