package com.csgo.trading.util;

import cn.hutool.core.util.StrUtil;

/**
 * 拼接配置文件中的接口根地址、路径与查询串。
 * 爬取服务与第三方探活的路由都来自 YAML，调用方不要再手写路径。
 */
public final class ApiRouteUtil {

    private ApiRouteUtil() {
    }

    /**
     * 拼出完整请求地址。
     * @param baseUrl 根地址，允许末尾斜杠
     * @param path 路径，允许不带前导斜杠
     * @param query 查询串，不含问号；为空则不追加
     * @return 完整 URL
     */
    public static String join(String baseUrl, String path, String query) {
        String base = StrUtil.removeSuffix(StrUtil.blankToDefault(baseUrl, "").trim(), "/");
        String route = StrUtil.blankToDefault(path, "").trim();
        if (StrUtil.isNotBlank(route) && !route.startsWith("/")) {
            route = "/" + route;
        }
        String url = base + route;
        if (StrUtil.isNotBlank(query)) {
            url = url + (url.contains("?") ? "&" : "?") + query.trim();
        }
        return url;
    }
}
