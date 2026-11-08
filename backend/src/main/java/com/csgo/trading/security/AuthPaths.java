package com.csgo.trading.security;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 请求路径工具，给登录拦截器和开放平台拦截器共用。
 * <p>
 * 去掉 context-path 和分号后的矩阵变量，避免白名单和开放路径判断被部署路径带偏。
 * </p>
 */
final class AuthPaths {
    private AuthPaths() {
    }

    /**
     * 取应用内路径，以 {@code /} 开头。
     * @param request 当前请求
     * @return 不含 context-path 的路径
     */
    static String withinApplication(HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri == null || uri.isEmpty()) {
            return "/";
        }
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        int semicolon = uri.indexOf(';');
        if (semicolon >= 0) {
            uri = uri.substring(0, semicolon);
        }
        if (uri.isEmpty()) {
            return "/";
        }
        return uri.startsWith("/") ? uri : "/" + uri;
    }

    /**
     * 判断是不是开放接口。管理端 {@code /api/open-platform} 不以 {@code /api/open/} 开头，不算开放接口。
     * @param path {@link #withinApplication(HttpServletRequest)} 的结果
     * @return 开放接口返回 true
     */
    static boolean isOpenApi(String path) {
        return "/api/open".equals(path) || (path != null && path.startsWith("/api/open/"));
    }
}
