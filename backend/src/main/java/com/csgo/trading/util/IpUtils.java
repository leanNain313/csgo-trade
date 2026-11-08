package com.csgo.trading.util;

import cn.hutool.core.util.StrUtil;
import jakarta.servlet.http.HttpServletRequest;

import java.util.regex.Pattern;

/**
 * 客户端真实 IP 地址解析工具类。
 * 按代理头优先级（X-Client-Ip → X-Forwarded-For → X-Real-IP → RemoteAddr）提取首个公网 IP。
 */
public final class IpUtils {

    private static final String UNKNOWN = "unknown";
    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$"
    );

    private IpUtils() {
    }

    public static String getClientIp(HttpServletRequest request) {
        if (request == null) {
            return UNKNOWN;
        }

        String ip = firstPublicIp(request.getHeader("X-Client-Ip"));
        if (isUnknown(ip)) {
            ip = firstPublicIp(request.getHeader("X-Client-IP"));
        }
        if (isUnknown(ip)) {
            ip = firstPublicIp(request.getHeader("X-Forwarded-For"));
        }
        if (isUnknown(ip)) {
            ip = firstPublicIp(request.getHeader("X-Real-IP"));
        }
        if (isUnknown(ip)) {
            ip = firstPublicIp(request.getRemoteAddr());
        }

        return normalizeIp(ip);
    }

    public static boolean isValidIp(String ip) {
        if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip.trim())) {
            return false;
        }
        ip = normalizeIp(ip.trim());
        if (IPV4_PATTERN.matcher(ip).matches()) {
            return true;
        }
        return ip.contains(":");
    }

    public static boolean isInternalIp(String ip) {
        if (StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip)) {
            return true;
        }
        ip = normalizeIp(ip);
        if ("127.0.0.1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip) || "localhost".equalsIgnoreCase(ip)) {
            return true;
        }
        if (ip.startsWith("127.")) {
            return true;
        }
        if (ip.startsWith("10.") || ip.startsWith("192.168.")) {
            return true;
        }
        if (ip.startsWith("172.")) {
            String[] parts = ip.split("\\.");
            if (parts.length >= 2) {
                try {
                    int second = Integer.parseInt(parts[1]);
                    return second >= 16 && second <= 31;
                } catch (NumberFormatException ignored) {
                    return false;
                }
            }
        }
        return false;
    }

    private static String firstPublicIp(String value) {
        if (StrUtil.isBlank(value) || UNKNOWN.equalsIgnoreCase(value.trim())) {
            return null;
        }
        String[] parts = value.split(",");
        for (String part : parts) {
            String ip = normalizeIp(part.trim());
            if (isValidIp(ip) && !isInternalIp(ip)) {
                return ip;
            }
        }
        return null;
    }

    static String normalizeIp(String ip) {
        if (StrUtil.isBlank(ip)) {
            return UNKNOWN;
        }
        ip = ip.trim();
        if ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) {
            return "127.0.0.1";
        }
        return ip;
    }

    private static boolean isUnknown(String ip) {
        return StrUtil.isBlank(ip) || UNKNOWN.equalsIgnoreCase(ip);
    }
}
