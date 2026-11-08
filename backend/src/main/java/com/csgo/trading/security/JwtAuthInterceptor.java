package com.csgo.trading.security;

import com.csgo.trading.dto.user.UserAuthCache;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.enums.UserRole;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.user.RbacService;
import com.csgo.trading.util.JwtUtil;
import com.csgo.trading.util.UserContext;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 登录拦截器。从 Authorization Bearer JWT 建立 SecurityContext，并同步填充 {@link UserContext}。
 * <p>
 * 替代原先的 {@code JwtAuthFilter}。Spring Security 的授权发生在 MVC 拦截器之前，
 * 过滤器链对接口放行后，由本拦截器决定哪些 {@code /api} 必须已登录。
 * 令牌无效或用户已禁用时不写入登录态。受保护路径没有登录态时返回 401。
 * 请求结束时清理线程变量，避免线程池复用串号。
 * </p>
 */
@Component
@RequiredArgsConstructor
public class JwtAuthInterceptor implements HandlerInterceptor {
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/user/login",
            "/api/user/register",
            "/api/user/reset-password",
            "/api/user/send-code",
            "/api/pay/notify/alipay");
    private static final String PUBLIC_BROAD_INDEX = "/api/broad-market/index";
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final RbacService rbacService;
    private final ObjectMapper objectMapper;

    /**
     * 解析 JWT。受保护接口没有登录态时写出 401 并中断。
     * 开放平台路径不要求登录 JWT。
     * @param request 当前请求
     * @param response 当前响应
     * @param handler 目标处理器
     * @return false 表示已拒绝，不再进入控制器
     * @throws Exception 写出 401 失败时
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        authenticate(request);
        if (requiresLogin(request) && !hasLogin()) {
            writeUnauthorized(response);
            clear();
            return false;
        }
        return true;
    }

    /**
     * 请求结束后清掉线程上的用户和安全上下文。
     * 仅在 {@link #preHandle} 返回 true 时由 Spring 调用。
     * @param request 当前请求
     * @param response 当前响应
     * @param handler 目标处理器
     * @param ex 控制器未处理的异常，已由全局异常处理时为空
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        clear();
    }

    /**
     * 验签成功且用户可用时写入登录态。匿名令牌不算已登录，会被正式登录态替换。
     * @param request 当前请求
     */
    private void authenticate(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return;
        }
        String token = header.substring(7);
        if (!jwtUtil.validateToken(token) || hasLogin()) {
            return;
        }
        Long userId = jwtUtil.getUserIdFromToken(token);
        String username = jwtUtil.getUsernameFromToken(token);
        String role = jwtUtil.getRoleFromToken(token);
        User user = userMapper.selectById(userId);
        if (user == null || (user.getStatus() != null && user.getStatus() == 0)) {
            return;
        }
        if (user.getRole() != null) {
            role = user.getRole();
        }
        boolean enabled = user.getStatus() == null || user.getStatus() == 1;
        UserAuthCache auth = rbacService.auth(userId, role);
        String primaryRole = auth.getPrimaryRole() != null ? auth.getPrimaryRole() : UserRole.USER.name();
        LoginUserDetails principal = new LoginUserDetails(userId, username, user.getPassword(),
                primaryRole, enabled, auth.getRoles(), auth.getPermissions());
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        UserContext.setUserId(userId);
        UserContext.setUsername(username);
        UserContext.setRole(primaryRole);
        UserContext.setPermissions(auth.getPermissions());
    }

    /**
     * 匿名令牌是安全过滤器放行后留下的，不能当成已登录。
     * @return 已有正式登录态时返回 true
     */
    private boolean hasLogin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }

    /**
     * 与原先安全配置的白名单一致：非 /api、开放接口、登录注册找回和 GET 大盘指数匿名可访问。
     * @param request 当前请求
     * @return 必须登录时返回 true
     */
    private boolean requiresLogin(HttpServletRequest request) {
        String path = AuthPaths.withinApplication(request);
        if (!path.startsWith("/api/") && !"/api".equals(path)) {
            return false;
        }
        if (AuthPaths.isOpenApi(path)) {
            return false;
        }
        if (PUBLIC_PATHS.contains(path)) {
            return false;
        }
        return !("GET".equalsIgnoreCase(request.getMethod()) && PUBLIC_BROAD_INDEX.equals(path));
    }

    /**
     * 未登录响应，结构和安全配置里的 401 一致。
     * @param response 当前响应
     * @throws Exception 写出失败时
     */
    private void writeUnauthorized(HttpServletResponse response) throws Exception {
        response.setStatus(401);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", 401);
        body.put("message", "未登录或登录已过期");
        body.put("data", null);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }

    /**
     * 释放 ThreadLocal 和 SecurityContext。
     */
    private void clear() {
        UserContext.clear();
        SecurityContextHolder.clearContext();
    }
}
