package com.csgo.trading.util;

import com.csgo.trading.enums.UserRole;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 当前登录用户上下文，基于 ThreadLocal 存储请求级用户信息。
 * 由 {@link com.csgo.trading.security.JwtAuthInterceptor} 在验签成功后写入，请求结束时清除。
 * <p>
 * 除用户 ID、用户名、主角色外，还保存该用户本次请求生效的 RBAC 权限码，
 * 供 {@link com.csgo.trading.aspect.PermissionAspect} 做接口级权限校验。
 * </p>
 */
public class UserContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();
    private static final ThreadLocal<String> ROLE = new ThreadLocal<>();
    private static final ThreadLocal<Set<String>> PERMISSIONS = new ThreadLocal<>();

    /**
     * 将当前登录用户 ID 绑定到请求线程的 ThreadLocal 中。
     * 通常在 JWT 拦截器验签成功后调用，供 Service 层获取操作者身份。
     * 必须在请求结束时调用 {@link #clear()} 释放，防止线程池复用导致数据串扰。
     * @param userId 用户主键 ID，可为 null
     */
    public static void setUserId(Long userId) {
        USER_ID.set(userId);
    }

    /**
     * 获取当前请求线程绑定的用户 ID。
     * 未登录或拦截器未执行时返回 null，调用方需自行判空。
     * 常用于数据权限过滤，确保用户只能操作自己的交易记录。
     * @return 当前登录用户 ID，未绑定时为 null
     */
    public static Long getUserId() {
        return USER_ID.get();
    }

    /**
     * 将当前登录用户名绑定到请求线程的 ThreadLocal 中。
     * 与 userId 同步写入，供操作日志记录操作者账号。
     * @param username 登录用户名，可为 null
     */
    public static void setUsername(String username) {
        USERNAME.set(username);
    }

    /**
     * 获取当前请求线程绑定的用户名。
     * 供审计日志、业务校验等场景标识当前操作者。
     * @return 当前登录用户名，未绑定时为 null
     */
    public static String getUsername() {
        return USERNAME.get();
    }

    /**
     * 将当前用户主角色绑定到请求线程的 ThreadLocal 中。
     * 主角色由用户拥有的角色里优先级最高的一个决定（ADMIN 优先），
     * 供 {@link #isAdmin()} 及既有按角色判断的业务逻辑使用。
     * @param role 主角色枚举名称
     */
    public static void setRole(String role) {
        ROLE.set(role);
    }

    /**
     * 获取当前请求线程绑定的主角色。
     * 未绑定时返回 null，调用 {@link UserRole#isAdmin} 前建议判空。
     * @return 角色枚举名称，未绑定时为 null
     */
    public static String getRole() {
        return ROLE.get();
    }

    /**
     * 判断当前登录用户是否拥有管理员角色。
     * 内部委托 {@link UserRole#isAdmin(String)} 与主角色比对。
     * @return {@code true} 表示当前用户为 ADMIN，{@code false} 表示非管理员或未登录
     */
    public static boolean isAdmin() {
        return UserRole.isAdmin(getRole());
    }

    /**
     * 写入当前请求生效的权限码集合。
     * @param permissions 权限码集合，可为空
     */
    public static void setPermissions(Collection<String> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            PERMISSIONS.set(Collections.emptySet());
            return;
        }
        PERMISSIONS.set(Collections.unmodifiableSet(new LinkedHashSet<>(permissions)));
    }

    /**
     * 获取当前请求生效的权限码集合。
     * @return 权限码集合，未绑定时为空集合
     */
    public static Set<String> getPermissions() {
        Set<String> permissions = PERMISSIONS.get();
        return permissions == null ? Collections.emptySet() : permissions;
    }

    /**
     * 判断当前登录用户是否具备指定权限码。
     * @param permission 权限码
     * @return 具备时返回 true
     */
    public static boolean hasPermission(String permission) {
        return permission != null && getPermissions().contains(permission);
    }

    /**
     * 清除当前线程中所有用户上下文信息。
     * 必须在请求处理完毕时调用（通常在拦截器 afterCompletion 中），防止 ThreadLocal 内存泄漏。
     */
    public static void clear() {
        USER_ID.remove();
        USERNAME.remove();
        ROLE.remove();
        PERMISSIONS.remove();
    }
}
