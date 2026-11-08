package com.csgo.trading.service.market.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.client.csqaqcrawl.CsqaqCrawlApiQueueProducer;
import com.csgo.trading.client.csqaqcrawl.CsqaqKlinePoint;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.entity.market.ItemKline;
import com.csgo.trading.entity.monitor.ItemMonitor;
import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;
import com.csgo.trading.enums.ItemKlineTable;
import com.csgo.trading.mapper.market.ItemKlineMapper;
import com.csgo.trading.mapper.monitor.ItemMonitorMapper;
import com.csgo.trading.mapper.monitor.PlatformWatchMapper;
import com.csgo.trading.service.item.ItemCategoryService;
import com.csgo.trading.service.item.MarketItemService;
import com.csgo.trading.service.market.ItemKlineService;
import com.csgo.trading.util.BroadMarketKlineTime;
import com.csgo.trading.util.CategoryIdParser;
import com.csgo.trading.util.OpenApiTime;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import com.csgo.trading.vo.market.BroadMarketKlineWindowVO;
import com.csgo.trading.vo.market.ItemKlineTrendVO;
import com.csgo.trading.vo.monitor.PlatformWatchItemVO;
import com.csgo.trading.vo.monitor.PlatformWatchManualSyncVO;
import com.csgo.trading.vo.monitor.PlatformWatchUserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 饰品 K 线实现。关注饰品的时 K、4 小时、日 K、周 K 差量各自独立调度。
 * 只有时 K 调用爬取服务；4 小时、日 K、周 K 在对应任务里用已入库时 K 计算。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ItemKlineServiceImpl implements ItemKlineService {

    /** 与爬取服务差量窗口一致的周期。 */
    public static final List<String> PERIODS = List.of("1hour", "4hour", "1day", "1week");
    /** 唯一向外部抓取的周期。 */
    public static final String HOUR_PERIOD = "1hour";
    /** 手动导入允许的周期：小时、日、周。 */
    private static final List<String> MANUAL_PERIODS = List.of("1hour", "1day", "1week");
    /** 手动导入单次 upsert 条数，避免一条 SQL 过大。 */
    private static final int MANUAL_SAVE_BATCH = 500;
    /** 全量计算起点：2023-08-01 00:00 +08:00，与爬取服务默认 since 一致。 */
    private static final long CUTOFF_2023_08_01_MS = 1690828800000L;
    private static final long DAY_MS = 24L * 3600 * 1000;
    /** 差量计算窗口，与爬取服务原窗口一致：4 小时近 2 天，日 K 近 3 天，周 K 近 3 周。 */
    private static final Map<String, Long> DELTA_WINDOW_MS = Map.of(
            "4hour", 2 * DAY_MS,
            "1day", 3 * DAY_MS,
            "1week", 21 * DAY_MS
    );
    private static final String SOURCE = "CSQAQ";
    private static final int DEFAULT_LIMIT = 300;
    /** 单次最多返回的根数。更早的历史由 beforeMs 翻页，不在一次请求里取全量。 */
    private static final int MAX_LIMIT = 1000;
    private static final int TREND_POINTS = 30;
    private static final long TREND_CACHE_MINUTES = 5L;

    private final ItemKlineMapper itemKlineMapper;
    private final PlatformWatchMapper platformWatchMapper;
    private final ItemMonitorMapper itemMonitorMapper;
    private final MarketItemService marketItemService;
    private final ItemCategoryService itemCategoryService;
    private final CsqaqCrawlApiQueueProducer crawlProducer;
    private final StringRedisTemplate redisTemplate;

    /**
     * 按磨损选表后读取一页 K 线。库里更早的历史用 beforeMs 继续翻页。
     */
    @Override
    public BroadMarketKlineWindowVO window(Integer goodId, String period, Integer limit, Long beforeMs) {
        if (goodId == null) {
            throw new RuntimeException("饰品不能为空");
        }
        String safePeriod = normalizePeriod(period);
        int size = limit == null ? DEFAULT_LIMIT : Math.min(Math.max(limit, 1), MAX_LIMIT);
        ItemKlineTable table = tableOf(goodId);
        String tableName = table.getTableName();
        List<BroadMarketKlinePointVO> points = beforeMs == null
                ? itemKlineMapper.selectLatestWindow(tableName, goodId, safePeriod, size)
                : itemKlineMapper.selectBeforeWindow(tableName, goodId, safePeriod, beforeMs, size);
        BroadMarketKlineWindowVO window = new BroadMarketKlineWindowVO();
        if (points == null || points.isEmpty()) {
            window.setPoints(List.of());
            window.setHasMore(false);
            return window;
        }
        window.setPoints(points);
        Long oldest = points.get(0).getTime();
        window.setHasMore(oldest != null
                && itemKlineMapper.existsBefore(tableName, goodId, safePeriod, oldest) != null);
        return window;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BroadMarketKlinePointVO> listByDate(Integer goodId, LocalDate startDate, LocalDate endDate,
                                                     String period, int maxPoints) {
        if (goodId == null) {
            throw new RuntimeException("饰品不能为空");
        }
        if (marketItemService.getByGoodId(goodId) == null) {
            throw new RuntimeException("饰品不存在");
        }
        if (StrUtil.isBlank(period)) {
            throw new RuntimeException("请指定 K 线类型");
        }
        OpenApiTime.requireOrder(startDate, endDate);
        String safePeriod = normalizePeriod(period);
        int limit = Math.max(1, maxPoints);
        ItemKlineTable table = tableOf(goodId);
        List<BroadMarketKlinePointVO> points = itemKlineMapper.selectRangeLimited(
                table.getTableName(), goodId, safePeriod,
                OpenApiTime.startInclusive(startDate), OpenApiTime.endInclusive(endDate), limit + 1);
        if (points != null && points.size() > limit) {
            throw new RuntimeException("区间内 K 线超过 " + limit + " 根，请缩小日期");
        }
        return points == null ? List.of() : points;
    }

    /**
     * 走势优先读 5 分钟缓存，未命中再查日 K 收盘价。
     */
    @Override
    public List<ItemKlineTrendVO> trends(List<Integer> goodIds) {
        List<ItemKlineTrendVO> result = new ArrayList<>();
        if (CollUtil.isEmpty(goodIds)) {
            return result;
        }
        for (Integer goodId : goodIds) {
            if (goodId == null) {
                continue;
            }
            ItemKlineTrendVO trend = new ItemKlineTrendVO();
            trend.setGoodId(goodId);
            trend.setCloses(loadCloses(goodId));
            result.add(trend);
        }
        return result;
    }

    /**
     * 关注饰品的单一周期差量。时 K 入队；其余周期在本任务内按窗口聚合。
     */
    @Override
    public String runWatchedDelta(String period) {
        String safePeriod = normalizePeriod(period);
        List<Integer> goodIds = platformWatchMapper.listGoodIds();
        if (HOUR_PERIOD.equals(safePeriod)) {
            int queued = enqueue(goodIds, CsqaqCrawlStrategyEnum.KLINE_DELTA, List.of(HOUR_PERIOD));
            return "已入队关注饰品时K差量 " + queued + " 条";
        }
        int items = 0;
        int rows = 0;
        int failed = 0;
        if (CollUtil.isNotEmpty(goodIds)) {
            for (Integer goodId : goodIds) {
                if (goodId == null) {
                    continue;
                }
                try {
                    rows += rebuildFromHours(goodId, safePeriod, false);
                    items++;
                } catch (Exception e) {
                    failed++;
                    log.warn("关注饰品 K 线差量聚合失败 goodId={} period={}", goodId, safePeriod, e);
                }
            }
        }
        String label = periodLabel(safePeriod);
        String summary = "关注饰品" + label + "差量完成，饰品 " + items + " 个，写入 " + rows + " 根";
        if (failed > 0) {
            throw new RuntimeException(summary + "，失败 " + failed + " 个");
        }
        return summary;
    }

    /**
     * 手动差量：每个 good_id 的四个周期各入队一次。
     */
    @Override
    public int enqueueDelta(List<Integer> goodIds) {
        return enqueue(goodIds, CsqaqCrawlStrategyEnum.KLINE_DELTA);
    }

    /**
     * 手动全量：每个 good_id 的四个周期各入队一次。
     */
    @Override
    public int enqueueFull(List<Integer> goodIds) {
        return enqueue(goodIds, CsqaqCrawlStrategyEnum.KLINE_FULL);
    }

    /**
     * 解析手动 JSON 后按周期桶 upsert。同一桶保留原始时间更晚的一根。
     */
    @Override
    public PlatformWatchManualSyncVO importManual(Integer goodId, String period, String payload) {
        if (goodId == null || goodId <= 0) {
            throw new RuntimeException("请选择饰品");
        }
        String safePeriod = StrUtil.trim(period);
        if (!MANUAL_PERIODS.contains(safePeriod)) {
            throw new RuntimeException("K线种类仅支持小时、日、周");
        }
        List<CsqaqKlinePoint> points = parseManualPayload(safePeriod, payload);
        int saved = 0;
        for (int from = 0; from < points.size(); from += MANUAL_SAVE_BATCH) {
            int to = Math.min(from + MANUAL_SAVE_BATCH, points.size());
            saved += savePoints(goodId, safePeriod, points.subList(from, to));
        }
        log.info("饰品 K 线手动导入 goodId={} period={} rows={}", goodId, safePeriod, saved);
        PlatformWatchManualSyncVO result = new PlatformWatchManualSyncVO();
        result.setSaved(saved);
        return result;
    }

    /**
     * 饰品加入关注后入队同步。已有时 K 则差量，没有时 K 才全量。
     * 移除关注不会删除 K 线，因此再次加入会命中已有时 K。
     * @param goodId 饰品 good_id
     */
    @Override
    public void enqueueOnJoin(Integer goodId) {
        if (goodId == null) {
            return;
        }
        if (hasHourKline(goodId)) {
            enqueueDelta(List.of(goodId));
            return;
        }
        enqueueFull(List.of(goodId));
    }

    @Override
    public List<PlatformWatchItemVO> listPlatformWatch(Long userId, String keyword, String categoryIds) {
        String text = StrUtil.trim(keyword);
        List<Long> expanded = itemCategoryService.expandWithDescendants(CategoryIdParser.parse(categoryIds));
        return platformWatchMapper.list(userId, StrUtil.isBlank(text) ? null : text, CollUtil.isEmpty(expanded) ? null : expanded);
    }

    @Override
    public List<PlatformWatchUserVO> listWatchUsers() {
        return platformWatchMapper.listUsers();
    }

    /**
     * 队列策略拿到时 K 之后写入对应磨损表。时间对齐到上海时区的小时起点。
     * 不在这里计算其它周期，那些周期由各自的队列任务处理。
     * @param goodId 饰品 good_id
     * @param period 周期
     * @param points 爬取结果
     * @return 写入条数
     */
    public int savePoints(Integer goodId, String period, List<CsqaqKlinePoint> points) {
        if (goodId == null || CollUtil.isEmpty(points)) {
            return 0;
        }
        String safePeriod = normalizePeriod(period);
        Map<Long, ItemKline> merged = new LinkedHashMap<>();
        Map<Long, Long> rawTime = new HashMap<>();
        for (CsqaqKlinePoint point : points) {
            if (point == null || point.getTime() == null || point.getOpen() == null || point.getClose() == null
                    || point.getHigh() == null || point.getLow() == null) {
                continue;
            }
            long raw = point.getTime();
            long stored = HOUR_PERIOD.equals(safePeriod) ? BroadMarketKlineTime.align(HOUR_PERIOD, raw) : raw;
            Long previous = rawTime.get(stored);
            if (previous != null && previous > raw) {
                continue;
            }
            rawTime.put(stored, raw);
            ItemKline row = new ItemKline();
            row.setSource(SOURCE);
            row.setGoodId(goodId);
            row.setPeriod(safePeriod);
            row.setPointTimeMs(stored);
            row.setOpenPrice(point.getOpen());
            row.setClosePrice(point.getClose());
            row.setHighPrice(point.getHigh());
            row.setLowPrice(point.getLow());
            row.setVolume(point.getVolume());
            row.setTurnover(point.getTurnover());
            merged.put(stored, row);
        }
        if (merged.isEmpty()) {
            return 0;
        }
        ItemKlineTable table = tableOf(goodId);
        itemKlineMapper.upsertBatch(table.getTableName(), new ArrayList<>(merged.values()));
        if ("1day".equals(safePeriod)) {
            redisTemplate.delete(trendKey(goodId));
        }
        return merged.size();
    }

    /**
     * 用已入库时 K 计算一个更高周期并 upsert。全量从 2023-08-01 起，差量沿用原抓取窗口。
     * 窗口起点会退到所在桶的起点，避免桶内时 K 不完整时开盘价缺失。
     * @param goodId 饰品 good_id
     * @param period 4hour、1day 或 1week
     * @param full true 为全量，false 为差量
     * @return 写入条数
     */
    public int rebuildFromHours(Integer goodId, String period, boolean full) {
        if (goodId == null) {
            return 0;
        }
        String safePeriod = normalizePeriod(period);
        if (HOUR_PERIOD.equals(safePeriod)) {
            throw new IllegalArgumentException("时 K 只通过抓取写入");
        }
        Long window = full ? null : DELTA_WINDOW_MS.get(safePeriod);
        if (!full && window == null) {
            throw new IllegalArgumentException("不支持的 K 线周期");
        }
        long now = System.currentTimeMillis();
        long windowStart = full ? CUTOFF_2023_08_01_MS : now - window;
        long start = BroadMarketKlineTime.align(safePeriod, windowStart);
        ItemKlineTable table = tableOf(goodId);
        List<BroadMarketKlinePointVO> hours = itemKlineMapper.selectRange(
                table.getTableName(), goodId, HOUR_PERIOD, start, now);
        List<ItemKline> rows = aggregate(goodId, safePeriod, hours);
        if (rows.isEmpty()) {
            log.info("饰品 K 线内部计算无结果 goodId={} period={} full={}", goodId, safePeriod, full);
            return 0;
        }
        itemKlineMapper.upsertBatch(table.getTableName(), rows);
        if ("1day".equals(safePeriod)) {
            redisTemplate.delete(trendKey(goodId));
        }
        log.info("饰品 K 线内部计算 goodId={} period={} full={} rows={}", goodId, safePeriod, full, rows.size());
        return rows.size();
    }

    /**
     * 该饰品在对应磨损分表里是否已经有时 K。
     * @param goodId 饰品 good_id
     * @return 至少有一根时返回 true
     */
    private boolean hasHourKline(Integer goodId) {
        ItemKlineTable table = tableOf(goodId);
        Integer hit = itemKlineMapper.existsByGoodAndPeriod(table.getTableName(), goodId, HOUR_PERIOD);
        return hit != null;
    }

    private int enqueue(List<Integer> goodIds, CsqaqCrawlStrategyEnum type) {
        return enqueue(goodIds, type, PERIODS);
    }

    /**
     * 按指定周期入队。手动同步仍走四个周期；定时差量只入队时 K。
     */
    private int enqueue(List<Integer> goodIds, CsqaqCrawlStrategyEnum type, List<String> periods) {
        if (CollUtil.isEmpty(goodIds) || type == null || CollUtil.isEmpty(periods)) {
            return 0;
        }
        int queued = 0;
        for (Integer goodId : goodIds) {
            if (goodId == null) {
                continue;
            }
            for (String period : periods) {
                Map<String, Object> params = new HashMap<>();
                params.put("goodId", goodId);
                params.put("period", period);
                if (crawlProducer.enqueue(type, params, false)) {
                    queued++;
                }
            }
        }
        log.info("饰品 K 线入队 type={} periods={} queued={}", type, periods, queued);
        return queued;
    }

    /**
     * 任务摘要里的周期中文名。
     */
    private String periodLabel(String period) {
        return switch (period) {
            case "4hour" -> "4小时K";
            case "1day" -> "日K";
            case "1week" -> "周K";
            default -> "时K";
        };
    }

    /**
     * 把时 K 收成目标周期。开盘取桶内第一根，收盘取最后一根，最高最低取极值，量额相加。
     */
    private List<ItemKline> aggregate(Integer goodId, String period, List<BroadMarketKlinePointVO> hours) {
        List<BroadMarketKlinePointVO> collapsed = BroadMarketKlineTime.collapse(HOUR_PERIOD, hours);
        Map<Long, List<BroadMarketKlinePointVO>> buckets = new LinkedHashMap<>();
        for (BroadMarketKlinePointVO hour : collapsed) {
            if (hour == null || hour.getTime() == null || hour.getOpen() == null || hour.getClose() == null
                    || hour.getHigh() == null || hour.getLow() == null) {
                continue;
            }
            long bucket = BroadMarketKlineTime.align(period, hour.getTime());
            buckets.computeIfAbsent(bucket, key -> new ArrayList<>()).add(hour);
        }
        List<ItemKline> rows = new ArrayList<>();
        for (Map.Entry<Long, List<BroadMarketKlinePointVO>> entry : buckets.entrySet()) {
            List<BroadMarketKlinePointVO> points = entry.getValue();
            BroadMarketKlinePointVO first = points.get(0);
            BroadMarketKlinePointVO last = points.get(points.size() - 1);
            BigDecimal high = null;
            BigDecimal low = null;
            Long volume = null;
            BigDecimal turnover = null;
            for (BroadMarketKlinePointVO point : points) {
                high = high == null ? point.getHigh() : high.max(point.getHigh());
                low = low == null ? point.getLow() : low.min(point.getLow());
                if (point.getVolume() != null) {
                    volume = volume == null ? point.getVolume() : volume + point.getVolume();
                }
                if (point.getTurnover() != null) {
                    turnover = turnover == null ? point.getTurnover() : turnover.add(point.getTurnover());
                }
            }
            if (high == null || low == null) {
                continue;
            }
            ItemKline row = new ItemKline();
            row.setSource(SOURCE);
            row.setGoodId(goodId);
            row.setPeriod(period);
            row.setPointTimeMs(entry.getKey());
            row.setOpenPrice(first.getOpen());
            row.setClosePrice(last.getClose());
            row.setHighPrice(high);
            row.setLowPrice(low);
            row.setVolume(volume);
            row.setTurnover(turnover);
            rows.add(row);
        }
        return rows;
    }

    private List<BigDecimal> loadCloses(Integer goodId) {
        String key = trendKey(goodId);
        String cached = redisTemplate.opsForValue().get(key);
        if (StrUtil.isNotBlank(cached)) {
            return JSONUtil.toList(cached, BigDecimal.class);
        }
        ItemKlineTable table = tableOf(goodId);
        List<BigDecimal> closes = itemKlineMapper.selectRecentDayCloses(table.getTableName(), goodId, TREND_POINTS);
        if (closes == null) {
            closes = List.of();
        }
        redisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(closes), TREND_CACHE_MINUTES, TimeUnit.MINUTES);
        return closes;
    }

    private ItemKlineTable tableOf(Integer goodId) {
        String wear = null;
        ItemMonitor monitor = itemMonitorMapper.selectOne(new LambdaQueryWrapper<ItemMonitor>()
                .eq(ItemMonitor::getGoodId, goodId)
                .last("LIMIT 1"));
        if (monitor != null) {
            wear = monitor.getWearLevel();
        }
        if (StrUtil.isBlank(wear)) {
            MarketItem marketItem = marketItemService.getByGoodId(goodId);
            if (marketItem != null) {
                wear = marketItem.getWearLevel();
            }
        }
        return ItemKlineTable.fromWear(wear);
    }

    /**
     * 读取手动导入 JSON。要求根对象里的 data 为 K 线数组，每根含 t、o、c、h、l。
     * t 支持数字或数字字符串，单位毫秒。时间对齐到所选周期起点。
     */
    private List<CsqaqKlinePoint> parseManualPayload(String period, String payload) {
        if (StrUtil.isBlank(payload)) {
            throw new RuntimeException("请粘贴或上传 JSON");
        }
        JSONObject root;
        try {
            root = JSONUtil.parseObj(payload);
        } catch (Exception e) {
            throw new RuntimeException("JSON 格式不正确");
        }
        Object codeRaw = root.get("code");
        if (codeRaw != null && !"200".equals(StrUtil.trim(String.valueOf(codeRaw)))) {
            throw new RuntimeException(StrUtil.blankToDefault(root.getStr("msg"), "JSON 业务码不是 200"));
        }
        JSONArray data;
        try {
            data = root.getJSONArray("data");
        } catch (Exception e) {
            throw new RuntimeException("data 必须是 K 线数组");
        }
        if (data == null || data.isEmpty()) {
            throw new RuntimeException("JSON 中没有 K 线数据");
        }
        Map<Long, CsqaqKlinePoint> merged = new LinkedHashMap<>();
        Map<Long, Long> rawTime = new HashMap<>();
        for (int i = 0; i < data.size(); i++) {
            JSONObject row;
            try {
                row = data.getJSONObject(i);
            } catch (Exception e) {
                throw new RuntimeException("第 " + (i + 1) + " 条 K 线格式不正确");
            }
            if (row == null) {
                throw new RuntimeException("第 " + (i + 1) + " 条 K 线格式不正确");
            }
            Long time = readManualTime(row.get("t"));
            BigDecimal open = row.getBigDecimal("o");
            BigDecimal close = row.getBigDecimal("c");
            BigDecimal high = row.getBigDecimal("h");
            BigDecimal low = row.getBigDecimal("l");
            if (time == null || open == null || close == null || high == null || low == null) {
                throw new RuntimeException("第 " + (i + 1) + " 条 K 线缺少 t、o、c、h、l");
            }
            long bucket = BroadMarketKlineTime.align(period, time);
            Long previous = rawTime.get(bucket);
            if (previous != null && previous > time) {
                continue;
            }
            rawTime.put(bucket, time);
            CsqaqKlinePoint point = new CsqaqKlinePoint();
            point.setTime(bucket);
            point.setOpen(open);
            point.setClose(close);
            point.setHigh(high);
            point.setLow(low);
            point.setVolume(readManualVolume(row.get("v")));
            merged.put(bucket, point);
        }
        if (merged.isEmpty()) {
            throw new RuntimeException("没有可写入的 K 线");
        }
        return new ArrayList<>(merged.values());
    }

    /**
     * 手动导入的时间戳。数字和数字字符串都按毫秒解析。
     */
    private Long readManualTime(Object raw) {
        if (raw == null) {
            return null;
        }
        String text = StrUtil.trim(String.valueOf(raw));
        if (StrUtil.isBlank(text) || "null".equals(text)) {
            return null;
        }
        try {
            return new BigDecimal(text).longValue();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 成交量可空。无法识别时忽略，不中断整次导入。
     */
    private Long readManualVolume(Object raw) {
        if (raw == null) {
            return null;
        }
        String text = StrUtil.trim(String.valueOf(raw));
        if (StrUtil.isBlank(text) || "null".equals(text)) {
            return null;
        }
        try {
            return new BigDecimal(text).longValue();
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String normalizePeriod(String period) {
        if (StrUtil.isBlank(period)) {
            return "1day";
        }
        String value = period.trim();
        if (!PERIODS.contains(value)) {
            throw new RuntimeException("不支持的 K 线周期");
        }
        return value;
    }

    private String trendKey(Integer goodId) {
        return CacheKeys.PREFIX + "item:kline:trend:" + goodId;
    }
}
