package com.csgo.trading.client.csqaqcrawl.strategy;

import cn.hutool.core.util.StrUtil;

import java.util.Map;

/**
 * 从爬取队列参数里取出饰品 K 线的 goodId 和周期。
 */
final class CsqaqCrawlKlineParams {

    private CsqaqCrawlKlineParams() {
    }

    static Integer goodId(Map<String, Object> params) {
        Object raw = params == null ? null : params.get("goodId");
        if (raw instanceof Number number) {
            return number.intValue();
        }
        if (raw == null || StrUtil.isBlank(String.valueOf(raw))) {
            throw new IllegalArgumentException("饰品 goodId 不能为空");
        }
        return Integer.valueOf(String.valueOf(raw));
    }

    static String period(Map<String, Object> params) {
        Object raw = params == null ? null : params.get("period");
        if (raw == null || StrUtil.isBlank(String.valueOf(raw))) {
            throw new IllegalArgumentException("K 线周期不能为空");
        }
        return String.valueOf(raw).trim();
    }
}
