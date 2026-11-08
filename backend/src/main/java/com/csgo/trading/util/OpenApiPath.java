package com.csgo.trading.util;

import cn.hutool.core.util.StrUtil;

/**
 * 开放接口路径规范化。
 * <p>
 * 接口表以路径为唯一标识。拦截器、目录补齐和管理保存都先走这里，
 * 避免查询串或末尾斜杠让同一接口对不上。
 * </p>
 */
public final class OpenApiPath {
    private OpenApiPath() {
    }

    /**
     * 收成以 {@code /} 开头、不带查询串和末尾斜杠的路径。
     * @param path 原始路径，可空
     * @return 规范化路径；空白时返回空串
     */
    public static String normalize(String path) {
        if (StrUtil.isBlank(path)) {
            return "";
        }
        String value = path.trim();
        int query = value.indexOf('?');
        if (query >= 0) {
            value = value.substring(0, query);
        }
        int semicolon = value.indexOf(';');
        if (semicolon >= 0) {
            value = value.substring(0, semicolon);
        }
        if (value.length() > 1 && value.endsWith("/")) {
            value = StrUtil.removeSuffix(value, "/");
        }
        if (StrUtil.isBlank(value)) {
            return "";
        }
        return value.startsWith("/") ? value : "/" + value;
    }
}
