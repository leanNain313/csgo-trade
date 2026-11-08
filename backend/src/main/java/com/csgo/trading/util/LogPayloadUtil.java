package com.csgo.trading.util;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 执行日志载荷工具：序列化请求/响应参数，过滤不可序列化对象，脱敏敏感字段并截断过长内容。
 */
public final class LogPayloadUtil {

    /** 单条日志 JSON 最大字符数 */
    public static final int MAX_LENGTH = 8000;

    private static final Pattern SENSITIVE_STRING_FIELD = Pattern.compile(
            "\"(password|newPassword|oldPassword|token|apiToken|accessToken|refreshToken|authorization)\"\\s*:\\s*\"[^\"]*\"",
            Pattern.CASE_INSENSITIVE);

    private LogPayloadUtil() {
    }

    /**
     * 将任意对象序列化为可写入日志的 JSON（脱敏 + 截断）。
     * @param value 任意对象，可为 null
     * @return JSON 字符串；null 返回 null
     */
    public static String toLogJson(Object value) {
        if (value == null) {
            return null;
        }
        if (shouldSkip(value)) {
            return "\"<" + value.getClass().getSimpleName() + ">\"";
        }
        try {
            String json = JSONUtil.toJsonStr(value);
            return truncate(maskSensitive(json));
        } catch (Exception e) {
            return truncate(String.valueOf(value));
        }
    }

    /**
     * 将方法参数数组序列化为日志 JSON，自动跳过 Servlet/文件流等不可序列化类型。
     * @param args 方法参数
     * @return JSON 字符串；无有效参数时返回 null
     */
    public static String toLogJson(Object[] args) {
        if (args == null || args.length == 0) {
            return null;
        }
        List<Object> filtered = new ArrayList<>(args.length);
        for (Object arg : args) {
            if (arg == null) {
                filtered.add(null);
                continue;
            }
            if (shouldSkip(arg)) {
                filtered.add("<" + arg.getClass().getSimpleName() + ">");
                continue;
            }
            filtered.add(arg);
        }
        if (filtered.isEmpty()) {
            return null;
        }
        try {
            return truncate(maskSensitive(JSONUtil.toJsonStr(filtered)));
        } catch (Exception e) {
            return truncate(String.valueOf(filtered));
        }
    }

    /**
     * 对已有 JSON/文本做脱敏与截断。
     * @param text 原始文本
     * @return 处理后的文本
     */
    public static String sanitizeText(String text) {
        if (StrUtil.isBlank(text)) {
            return text;
        }
        return truncate(maskSensitive(text));
    }

    /**
     * 截断过长字符串。
     * @param text 原文
     * @return 截断后文本
     */
    public static String truncate(String text) {
        if (text == null) {
            return null;
        }
        if (text.length() <= MAX_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_LENGTH) + "...(truncated)";
    }

    private static String maskSensitive(String json) {
        if (StrUtil.isBlank(json)) {
            return json;
        }
        return SENSITIVE_STRING_FIELD.matcher(json).replaceAll("\"$1\":\"***\"");
    }

    private static boolean shouldSkip(Object value) {
        if (value instanceof ServletRequest
                || value instanceof ServletResponse
                || value instanceof MultipartFile
                || value instanceof BindingResult
                || value instanceof InputStream
                || value instanceof OutputStream) {
            return true;
        }
        String name = value.getClass().getName().toLowerCase(Locale.ROOT);
        return name.contains("httpservletrequest")
                || name.contains("httpservletresponse")
                || name.contains("multipartfile")
                || name.contains("standardmultipart");
    }
}
