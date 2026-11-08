package com.csgo.trading.util;

import cn.hutool.core.util.StrUtil;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 开放平台客户端 IP 解析。
 * <p>
 * 与 {@link IpUtils#getClientIp} 不同，这里保留内网地址。白名单要比对调用方真实来源，
 * 本机 {@code 127.0.0.1} 和反向代理后的地址都需要能登记。优先取 {@code X-Forwarded-For} 最左侧合法 IP。
 * </p>
 */
public final class OpenApiIpResolver {
    private static final String UNKNOWN = "unknown";

    private OpenApiIpResolver() {
    }

    /**
     * 解析本次请求应参与白名单比对的 IP。
     * @param request 当前请求
     * @return 规范化后的 IP；无法识别时返回 {@code unknown}
     */
    public static String resolve(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN;
        }
        String ip = firstValid(request.getHeader("X-Forwarded-For"));
        if (ip == null) {
            ip = firstValid(request.getHeader("X-Real-IP"));
        }
        if (ip == null) {
            ip = firstValid(request.getRemoteAddr());
        }
        return ip == null ? UNKNOWN : ip;
    }

    /**
     * 把管理员录入的 IP 规范成与 {@link #resolve} 相同的形式。
     * @param raw 原始文本
     * @return 合法 IP
     * @throws IllegalArgumentException 空白或格式不合法时
     */
    public static String normalizeRequired(String raw) {
        String ip = firstValid(raw);
        if (ip == null) {
            throw new IllegalArgumentException("IP 格式不正确");
        }
        return ip;
    }

    /**
     * 取逗号分隔列表中第一个合法 IP，内网地址同样接受。
     * @param value 单个 IP 或 {@code X-Forwarded-For} 列表
     * @return 规范化 IP；没有合法值时返回 null
     */
    private static String firstValid(String value) {
        if (StrUtil.isBlank(value) || UNKNOWN.equalsIgnoreCase(value.trim())) {
            return null;
        }
        String[] parts = value.split(",");
        for (String part : parts) {
            String ip = IpUtils.normalizeIp(part);
            if (IpUtils.isValidIp(ip) && !UNKNOWN.equalsIgnoreCase(ip)) {
                return ip;
            }
        }
        return null;
    }
}
