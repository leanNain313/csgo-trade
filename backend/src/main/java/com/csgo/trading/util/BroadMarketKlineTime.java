package com.csgo.trading.util;

import cn.hutool.core.collection.CollUtil;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 把大盘 K 线时间对齐到上海时区的周期起点。
 * <p>
 * SteamDT 已收盘的 K 线时间接近周期结束（如日 K 23:55、时 K 55 分），未收盘的一根则带当前时刻。
 * 若按原始毫秒入库，同一根会被写成多条。这里收成周期起点，供唯一键覆盖更新。
 * </p>
 */
public final class BroadMarketKlineTime {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private BroadMarketKlineTime() {
    }

    /**
     * 对齐单根时间。无法识别的周期保持原值。
     * @param period 1hour / 4hour / 1day / 7day / 1week
     * @param timeMs 原始毫秒时间戳
     * @return 周期起点毫秒。周 K 取该时刻所在周的周一 00:00
     */
    public static long align(String period, long timeMs) {
        ZonedDateTime time = Instant.ofEpochMilli(timeMs).atZone(ZONE);
        ZonedDateTime aligned = switch (period == null ? "" : period) {
            case "1hour" -> time.truncatedTo(ChronoUnit.HOURS);
            case "4hour" -> time.truncatedTo(ChronoUnit.DAYS).plusHours((time.getHour() / 4) * 4L);
            case "1day", "7day" -> time.truncatedTo(ChronoUnit.DAYS);
            case "1week" -> {
                ZonedDateTime day = time.truncatedTo(ChronoUnit.DAYS);
                yield day.minusDays(day.getDayOfWeek().getValue() - 1L);
            }
            default -> time;
        };
        return aligned.toInstant().toEpochMilli();
    }

    /**
     * 同一周期桶只保留原始时间更晚的一根，并把时间改成桶起点。
     * @param period K 线周期
     * @param points 上游或库中的点，允许为 null
     * @return 按时间升序的点；会改写入选点的 time
     */
    public static List<BroadMarketKlinePointVO> collapse(String period, List<BroadMarketKlinePointVO> points) {
        if (CollUtil.isEmpty(points)) {
            return List.of();
        }
        Map<Long, BroadMarketKlinePointVO> latest = new LinkedHashMap<>();
        Map<Long, Long> rawTime = new HashMap<>();
        for (BroadMarketKlinePointVO point : points) {
            if (point == null || point.getTime() == null) {
                continue;
            }
            long raw = point.getTime();
            long bucket = align(period, raw);
            Long previous = rawTime.get(bucket);
            if (previous != null && previous > raw) {
                continue;
            }
            rawTime.put(bucket, raw);
            point.setTime(bucket);
            latest.put(bucket, point);
        }
        List<BroadMarketKlinePointVO> result = new ArrayList<>(latest.values());
        result.sort(Comparator.comparing(BroadMarketKlinePointVO::getTime));
        return result;
    }
}
