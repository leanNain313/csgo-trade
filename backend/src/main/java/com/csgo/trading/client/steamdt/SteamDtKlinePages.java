package com.csgo.trading.client.steamdt;

import com.csgo.trading.vo.market.BroadMarketKlinePointVO;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 把 SteamDT 大盘 K 线按 {@code maxTime} 向过去翻页，并按时间戳拼成一段区间。
 * <p>
 * 单页最多 {@code pageSize} 根。满页且最早一根仍晚于起始时间时，用最早一根的秒级时间戳作为下一页 {@code maxTime}。
 * 同一时间戳只保留第一次出现的点。调用方负责页间休眠。
 * </p>
 */
public final class SteamDtKlinePages {
    private SteamDtKlinePages() {
    }

    /**
     * 拉取一页。{@code maxTimeSeconds} 为空表示不传 maxTime，取接口默认的最新一页。
     */
    @FunctionalInterface
    public interface PageLoader {
        /**
         * @param maxTimeSeconds 上一页最早 K 线的秒级时间戳；首页可为 null
         * @return 本页 K 线，时间戳为毫秒；空列表表示没有更多数据
         */
        List<BroadMarketKlinePointVO> load(Long maxTimeSeconds);
    }

    /**
     * 拼接 [startMs, endMs] 内的 K 线。
     * <ol>
     * <li>endMs 为空时首页不传 maxTime；否则首页 maxTime 为 endMs 的秒值。</li>
     * <li>丢弃区间外的点，并按毫秒时间戳去重。</li>
     * <li>本页不足 pageSize、没有新时间戳、最早一根已盖住 startMs，或 maxTime 无法再向过去移动时停止。</li>
     * </ol>
     * @param startMs 起始毫秒（含），null 表示不限制过去
     * @param endMs 结束毫秒（含），null 表示首页取最新
     * @param pageSize 满页条数，小于 1 时按 70
     * @param maxPages 最多请求次数，小于 1 时按 1
     * @param loader 单页加载器
     * @return 按时间升序的 K 线
     */
    public static List<BroadMarketKlinePointVO> collect(Long startMs, Long endMs, int pageSize, int maxPages,
                                                        PageLoader loader) {
        int size = pageSize < 1 ? 70 : pageSize;
        int pages = maxPages < 1 ? 1 : maxPages;
        Long cursor = endMs == null ? null : endMs / 1000;
        Set<Long> seen = new LinkedHashSet<>();
        List<BroadMarketKlinePointVO> accepted = new ArrayList<>();
        for (int page = 0; page < pages; page++) {
            List<BroadMarketKlinePointVO> rows = loader.load(cursor);
            if (rows == null || rows.isEmpty()) {
                break;
            }
            long oldest = Long.MAX_VALUE;
            boolean anyNew = false;
            for (BroadMarketKlinePointVO row : rows) {
                if (row == null || row.getTime() == null) {
                    continue;
                }
                long time = row.getTime();
                if (time < oldest) {
                    oldest = time;
                }
                if (!seen.add(time)) {
                    continue;
                }
                anyNew = true;
                if (startMs != null && time < startMs) {
                    continue;
                }
                if (endMs != null && time > endMs) {
                    continue;
                }
                accepted.add(row);
            }
            long nextCursor = oldest == Long.MAX_VALUE ? -1 : oldest / 1000;
            boolean shortPage = rows.size() < size;
            boolean coveredStart = startMs != null && oldest <= startMs;
            boolean stuck = nextCursor < 0 || (cursor != null && nextCursor >= cursor);
            if (shortPage || !anyNew || coveredStart || stuck) {
                break;
            }
            cursor = nextCursor;
        }
        accepted.sort(Comparator.comparing(BroadMarketKlinePointVO::getTime));
        return accepted;
    }
}
