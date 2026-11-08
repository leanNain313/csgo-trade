package com.csgo.trading.enums;

/**
 * 用户角色枚举，定义系统中的权限等级。
 * 目前支持普通用户（USER）和管理员（ADMIN）两种角色。
 * 角色值写入 JWT Claims，由 Spring Security {@code @PreAuthorize} 与 JWT Filter 校验。
 */
public enum UserRole {
    /** 普通注册用户，可管理个人交易记录与库存 */
    USER,
    /** 系统管理员，可访问后台管理接口与定时任务配置 */
    ADMIN;
    /**
     * 判断给定角色字符串是否对应管理员权限。
     * 与 {@link #ADMIN}.name() 进行精确字符串比对，大小写敏感。
     * role 为 null 或非 ADMIN 时均返回 false，供拦截器与 {@link com.csgo.trading.util.UserContext#isAdmin()} 使用。
     * @param role JWT 中携带的角色枚举名称
     * @return {@code true} 表示管理员，{@code false} 表示非管理员
     */
    public static boolean isAdmin(String role) {
        return ADMIN.name().equals(role);
    }
}
