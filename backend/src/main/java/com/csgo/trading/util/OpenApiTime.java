package com.csgo.trading.util;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * 开放接口日期区间换算。
 * <p>
 * 调用方传入的 {@code yyyy-MM-dd} 按上海时区理解成闭区间：开始日 00:00:00.000 到结束日最后一毫秒。
 * </p>
 */
public final class OpenApiTime {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private OpenApiTime() {
    }

    /**
     * 校验起止日期都存在，且开始日不晚于结束日。
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @throws IllegalArgumentException 缺失或顺序颠倒时
     */
    public static void requireOrder(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("开始日期和结束日期不能为空");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("开始日期不能晚于结束日期");
        }
    }

    /**
     * 开始日 00:00:00.000（含）的毫秒时间戳。
     * @param date 开始日期
     * @return 区间下界，含
     */
    public static long startInclusive(LocalDate date) {
        return date.atStartOfDay(ZONE).toInstant().toEpochMilli();
    }

    /**
     * 结束日 23:59:59.999（含）的毫秒时间戳。
     * @param date 结束日期
     * @return 区间上界，含
     */
    public static long endInclusive(LocalDate date) {
        return date.plusDays(1).atStartOfDay(ZONE).toInstant().toEpochMilli() - 1;
    }
}
