package com.csgo.trading.service.market.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.client.common.BroadMarketClientException;
import com.csgo.trading.client.csqaq.CsqaqApiClient;
import com.csgo.trading.client.csqaq.CsqaqApiQueueProducer;
import com.csgo.trading.client.csqaq.CsqaqBroadKlineResponse;
import com.csgo.trading.client.csqaq.CsqaqTaskParams;
import com.csgo.trading.client.steamdt.SteamDtKlinePager;
import com.csgo.trading.client.steamdt.SteamDtOpenClient;
import com.csgo.trading.client.steamdt.SteamDtWebClient;
import com.csgo.trading.client.steamdt.SteamDtWebResponse;
import com.csgo.trading.config.properties.BroadMarketProperties;
import com.csgo.trading.config.properties.CsqaqProperties;
import com.csgo.trading.config.properties.SteamDtWebProperties;
import com.csgo.trading.entity.market.BroadMarketDailyTurnover;
import com.csgo.trading.entity.market.BroadMarketKline;
import com.csgo.trading.entity.market.BroadMarketStatSnapshot;
import com.csgo.trading.entity.market.BroadMarketSyncLog;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.mapper.market.BroadMarketDailyTurnoverMapper;
import com.csgo.trading.mapper.market.BroadMarketKlineMapper;
import com.csgo.trading.mapper.market.BroadMarketStatSnapshotMapper;
import com.csgo.trading.mapper.market.BroadMarketSyncLogMapper;
import com.csgo.trading.service.market.BroadMarketService;
import com.csgo.trading.util.BroadMarketKlineTime;
import com.csgo.trading.util.OpenApiTime;
import com.csgo.trading.vo.market.BroadMarketDataStatusVO;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import com.csgo.trading.vo.market.BroadMarketKlineWindowVO;
import com.csgo.trading.vo.market.BroadMarketOverviewVO;
import com.csgo.trading.vo.market.BroadMarketRefreshVO;
import com.csgo.trading.vo.market.BroadMarketTurnoverVO;
import com.csgo.trading.vo.market.CsqaqIndexQuoteVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 大盘行情服务实现：采集 SteamDT 统计、开放平台大盘指数、SteamDT K 线与 CSQAQ K 线并落库查询。
 * <p>
 * 写路径记录 {@link BroadMarketSyncLog}；指数短缓存于 Redis；
 * 响应摘要使用 Hutool {@link DigestUtil#sha256Hex(String)}，与用户模块摘要工具选型一致。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BroadMarketServiceImpl implements BroadMarketService {
    private static final String STEAMDT = "STEAMDT_WEB";
    private static final String STEAMDT_KLINE = "STEAMDT";
    private static final long STEAMDT_INDEX_ID = 0L;
    private static final List<String> STEAMDT_PERIODS = List.of("1hour", "1day", "1week");
    private static final String CSQAQ = "CSQAQ";
    private static final String SUMMARY = "SUMMARY";
    private static final String KLINE = "KLINE";
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final int KLINE_UPSERT_BATCH_SIZE = 200;
    /** 指数缓存与大盘采集周期对齐，避免页面频繁冷启动空白 */
    private static final long INDEX_CACHE_MINUTES = 30;
    private final Object indexLoadLock = new Object();
    /** 热数据窗口：时 K 5 小时、日 K 3 天、周 K 14 天；CSQAQ 的 4H 仍为 4 小时、7D 仍为 7 天 */
    private static final Map<String, Duration> INCREMENTAL_WINDOWS = Map.of(
            "1hour", Duration.ofHours(5),
            "4hour", Duration.ofHours(4),
            "1day", Duration.ofDays(3),
            "7day", Duration.ofDays(7),
            "1week", Duration.ofDays(14)
    );
    private static final TypeReference<List<BroadMarketKlinePointVO>> KLINE_LIST = new TypeReference<>() {
    };

    private final SteamDtWebClient steamDtWebClient;
    private final SteamDtOpenClient steamDtOpenClient;
    private final SteamDtKlinePager steamDtKlinePager;
    private final SteamDtWebProperties steamDtWebProperties;
    private final BroadMarketProperties broadMarketProperties;
    private final CsqaqApiClient csqaqApiClient;
    private final CsqaqProperties csqaqProperties;
    private final CsqaqApiQueueProducer csqaqApiQueueProducer;
    private final BroadMarketKlineMapper klineMapper;
    private final BroadMarketStatSnapshotMapper snapshotMapper;
    private final BroadMarketDailyTurnoverMapper dailyTurnoverMapper;
    private final BroadMarketSyncLogMapper syncLogMapper;
    private final RedisCacheService cacheService;

    /**
     * {@inheritDoc}
     * <p>内部调用 {@link #refresh(boolean)} 且 {@code fullSync=false}。</p>
     */
    @Override
    public BroadMarketRefreshVO refreshAll() {
        return refresh(false);
    }

    /**
     * {@inheritDoc}
     * <p>内部调用 {@link #refresh(boolean)} 且 {@code fullSync=true}。</p>
     */
    @Override
    public BroadMarketRefreshVO refreshFull() {
        return refresh(true);
    }

    private BroadMarketRefreshVO refresh(boolean fullSync) {
        LocalDateTime startedAt = now();
        purgeExpiredPayloads(startedAt);
        List<String> errors = new ArrayList<>();
        boolean summaryOk = false;
        boolean indexOk = false;
        List<String> periods = configuredPeriods();

        try {
            syncSummary();
            summaryOk = true;
        } catch (Exception e) {
            errors.add("SteamDT: " + messageOf(e));
            log.warn("同步 SteamDT 大盘统计失败", e);
        }
        try {
            syncSteamDtIndexQuote();
            indexOk = true;
        } catch (Exception e) {
            errors.add("SteamDT指数: " + messageOf(e));
            log.warn("同步 SteamDT 大盘指数失败", e);
        }

        for (String period : periods) {
            Map<String, Object> params = Map.of(
                    CsqaqTaskParams.PERIOD, period,
                    CsqaqTaskParams.FULL_SYNC, fullSync);
            csqaqApiQueueProducer.enqueue(CsqaqApiStrategyEnum.BROAD_KLINE, params);
        }
        int steamDtKlineOk = syncSteamDtPeriods(fullSync, errors);
        String modeLabel = fullSync ? "全量" : "差量";
        String message = errors.isEmpty()
                ? "SteamDT 概览、指数与 K 线已同步，CSQAQ K 线已入队后台刷新（" + modeLabel + "）"
                : "部分数据刷新失败: " + String.join("; ", errors);
        BroadMarketRefreshVO result = new BroadMarketRefreshVO();
        result.setLastRefreshedAt(startedAt);
        result.setMessage(message);
        result.setSummaryOk(summaryOk);
        result.setIndexOk(indexOk);
        result.setKlineOk(steamDtKlineOk == STEAMDT_PERIODS.size());
        result.setKlineSuccessCount(steamDtKlineOk);
        result.setKlineTotalCount(STEAMDT_PERIODS.size());
        return result;
    }

    /**
     * 按热窗口或全历史同步 SteamDT 三个周期。单周期失败记入 errors，不中断其余周期。
     * @param fullSync true 时从当前时间一直翻到接口不足一页
     * @param errors 失败摘要，调用方展示
     * @return 成功周期数
     */
    private int syncSteamDtPeriods(boolean fullSync, List<String> errors) {
        int success = 0;
        for (String period : STEAMDT_PERIODS) {
            try {
                boolean bootstrap = !fullSync && !hasKlineData(STEAMDT_KLINE, STEAMDT_INDEX_ID, period);
                if (fullSync || bootstrap) {
                    syncSteamDt(period, null, null, true);
                    if (bootstrap) {
                        log.info("SteamDT 大盘 K 线空库 bootstrap 全量写入 period={}", period);
                    }
                } else {
                    syncSteamDt(period, incrementalCutoffMs(period), Instant.now().toEpochMilli(), false);
                }
                success++;
            } catch (Exception e) {
                errors.add("SteamDT " + period + ": " + messageOf(e));
                log.warn("同步 SteamDT 大盘 K 线失败 period={}", period, e);
            }
        }
        return success;
    }

    /**
     * 拉取并落库一个 SteamDT 周期。
     * @param period 1hour / 1day / 1week
     * @param startMs 起始毫秒，null 表示不限制过去
     * @param endMs 结束毫秒，null 表示首页取最新
     * @param forceRebuild true 时无论区间是否碰到历史都重建冷热缓存
     * @return 写入条数
     */
    private int syncSteamDt(String period, Long startMs, Long endMs, boolean forceRebuild) {
        int klineType = steamDtKlineType(period);
        BroadMarketSyncLog request = beginLog(STEAMDT_KLINE, KLINE, period,
                steamDtWebProperties.getBaseUrl() + steamDtWebProperties.getKlinePath(),
                "klineType=" + klineType + "&startMs=" + startMs + "&endMs=" + endMs);
        try {
            List<BroadMarketKlinePointVO> points = steamDtKlinePager.fetch(klineType, startMs, endMs);
            List<BroadMarketKline> records = toKlineRecords(STEAMDT_KLINE, STEAMDT_INDEX_ID, period, points, request.getId());
            upsertKlineBatch(records);
            if (forceRebuild || touchesColdWindow(points, period)) {
                rebuildKlineCache(STEAMDT_KLINE, STEAMDT_INDEX_ID, period);
            } else {
                refreshHotKlineCache(STEAMDT_KLINE, STEAMDT_INDEX_ID, period);
            }
            finishSuccess(request, 200, "rows=" + records.size(), records.size(), false);
            return records.size();
        } catch (BroadMarketClientException e) {
            finishFailure(request, e.getHttpStatus(), e.getErrorCode(), e.getMessage());
            throw e;
        } catch (Exception e) {
            finishFailure(request, null, "PROCESS_ERROR", messageOf(e));
            throw e;
        }
    }

    private int steamDtKlineType(String period) {
        return switch (period) {
            case "1hour" -> 1;
            case "1day" -> 2;
            case "1week" -> 3;
            default -> throw new IllegalArgumentException("不支持的 SteamDT K 线周期: " + period);
        };
    }

    private boolean touchesColdWindow(List<BroadMarketKlinePointVO> points, String period) {
        long cutoff = incrementalCutoffMs(period);
        for (BroadMarketKlinePointVO point : points) {
            if (point.getTime() != null && point.getTime() < cutoff) {
                return true;
            }
        }
        return false;
    }

    private void syncSummary() {
        BroadMarketSyncLog request = beginLog(STEAMDT, SUMMARY, null,
                steamDtWebProperties.getBaseUrl() + steamDtWebProperties.getSummaryPath(), null);
        try {
            SteamDtWebResponse response = steamDtWebClient.fetchSummary();
            LocalDateTime observedAt = now();
            BroadMarketStatSnapshot snapshot = toSnapshot(response.data(), observedAt, request.getId());
            snapshotMapper.insert(snapshot);
            updateDailyTurnover(snapshot);
            initializeYesterday(response.data(), observedAt);
            finishSuccess(request, response.httpStatus(), response.body(), 1);
        } catch (BroadMarketClientException e) {
            finishFailure(request, e.getHttpStatus(), e.getErrorCode(), e.getMessage());
            throw e;
        } catch (Exception e) {
            finishFailure(request, null, "PROCESS_ERROR", messageOf(e));
            throw e;
        }
    }

    private void syncKline(String period, boolean fullSync) {
        Long indexId = csqaqProperties.getBroadIndexId();
        boolean bootstrap = !fullSync && !hasKlineData(CSQAQ, indexId, period);
        boolean writeAllPoints = fullSync || bootstrap;
        Long cutoffMs = writeAllPoints ? null : incrementalCutoffMs(period);

        BroadMarketSyncLog request = beginLog(CSQAQ, KLINE, period,
                csqaqProperties.getBaseUrl() + "/api/v1/sub/kline",
                "id=" + indexId + "&type=" + period
                        + (writeAllPoints ? "&mode=full" : "&mode=incremental&cutoffMs=" + cutoffMs));
        try {
            CsqaqBroadKlineResponse response = csqaqApiClient.fetchBroadKline(indexId, period);
            List<BroadMarketKlinePointVO> points = response.getPoints();
            if (cutoffMs != null) {
                long cutoff = cutoffMs;
                points = points.stream()
                        .filter(p -> p.getTime() != null && p.getTime() >= cutoff)
                        .toList();
            }

            List<BroadMarketKline> records = toKlineRecords(CSQAQ, indexId, period, points, request.getId());
            upsertKlineBatch(records);
            if (writeAllPoints) {
                rebuildKlineCache(CSQAQ, indexId, period);
            } else {
                refreshHotKlineCache(CSQAQ, indexId, period);
            }
            finishSuccess(request, response.getHttpStatus(), response.getRawBody(),
                    records.size(), writeAllPoints);
            if (bootstrap) {
                log.info("大盘 K 线空库 bootstrap 全量写入 period={} count={}", period, records.size());
            }
        } catch (BroadMarketClientException e) {
            finishFailure(request, e.getHttpStatus(), e.getErrorCode(), e.getMessage());
            throw e;
        } catch (Exception e) {
            finishFailure(request, null, "PROCESS_ERROR", messageOf(e));
            throw e;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void executeSyncIndexQuote() {
        syncSteamDtIndexQuote();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void executeSyncKline(String period, boolean fullSync) {
        syncKline(period, fullSync);
    }

    private boolean hasKlineData(String source, Long indexId, String period) {
        Long count = klineMapper.countByIndexPeriod(source, indexId, period);
        return count != null && count > 0;
    }

    /**
     * 转成待 upsert 的行。时间先对齐到周期起点，同一根只留最新快照，避免未收盘 K 线每次同步新增一条。
     */
    private List<BroadMarketKline> toKlineRecords(String source, Long indexId, String period,
                                                  List<BroadMarketKlinePointVO> points, Long syncLogId) {
        List<BroadMarketKlinePointVO> aligned = BroadMarketKlineTime.collapse(period, points);
        List<BroadMarketKline> records = new ArrayList<>(aligned.size());
        for (BroadMarketKlinePointVO point : aligned) {
            BroadMarketKline record = new BroadMarketKline();
            record.setSource(source);
            record.setIndexId(indexId);
            record.setPeriod(period);
            record.setPointTimeMs(point.getTime());
            record.setOpenPrice(point.getOpen());
            record.setClosePrice(point.getClose());
            record.setHighPrice(point.getHigh());
            record.setLowPrice(point.getLow());
            record.setVolume(point.getVolume());
            record.setTurnover(point.getTurnover());
            record.setSyncLogId(syncLogId);
            records.add(record);
        }
        return records;
    }

    private Long incrementalCutoffMs(String period) {
        Duration window = INCREMENTAL_WINDOWS.getOrDefault(period, Duration.ofDays(1));
        return Instant.now().minus(window).toEpochMilli();
    }

    private void upsertKlineBatch(List<BroadMarketKline> records) {
        if (records.isEmpty()) {
            return;
        }
        for (int i = 0; i < records.size(); i += KLINE_UPSERT_BATCH_SIZE) {
            int end = Math.min(i + KLINE_UPSERT_BATCH_SIZE, records.size());
            klineMapper.upsertBatch(records.subList(i, end));
        }
    }

    private BroadMarketStatSnapshot toSnapshot(JsonNode data, LocalDateTime observedAt, Long syncLogId) {
        BroadMarketStatSnapshot snapshot = new BroadMarketStatSnapshot();
        snapshot.setSource(STEAMDT);
        snapshot.setStatDate(observedAt.toLocalDate());
        snapshot.setObservedAt(observedAt);
        snapshot.setUpstreamUpdateTime(longValue(data, "updateTime"));
        snapshot.setBroadMarketIndex(decimal(data, "broadMarketIndex"));
        snapshot.setDiffYesterday(decimal(data, "diffYesterday"));
        snapshot.setDiffYesterdayRatio(decimal(data, "diffYesterdayRatio"));
        JsonNode today = data.path("todayStatistics");
        snapshot.setTodayTurnover(decimal(today, "turnover"));
        snapshot.setTodayTradeNum(longValue(today, "tradeNum"));
        snapshot.setTodayAddNum(longValue(today, "addNum"));
        snapshot.setTodayAddValuation(decimal(today, "addValuation"));
        snapshot.setTodayTradeAmountRatio(decimal(today, "tradeAmountRatio"));
        snapshot.setTodayTradeVolumeRatio(decimal(today, "tradeVolumeRatio"));
        snapshot.setTodayAddNumRatio(decimal(today, "addNumRatio"));
        snapshot.setTodayAddAmountRatio(decimal(today, "addAmountRatio"));
        snapshot.setSurviveNum(longValue(data, "surviveNum"));
        snapshot.setHoldersNum(longValue(data, "holdersNum"));
        snapshot.setRiseFallType(text(data, "riseFallType"));
        snapshot.setRiseFallDays(intValue(data, "riseFallDays"));
        snapshot.setPerformanceScore(intValue(data.path("transPerformanceTrend"), "performanceScore"));
        snapshot.setRawSyncLogId(syncLogId);
        return snapshot;
    }

    private void updateDailyTurnover(BroadMarketStatSnapshot snapshot) {
        LocalDate date = snapshot.getStatDate();
        BigDecimal latest = Objects.requireNonNullElse(snapshot.getTodayTurnover(), BigDecimal.ZERO);
        BroadMarketDailyTurnover daily = dailyTurnoverMapper.selectBySourceDate(STEAMDT, date);
        if (daily == null) {
            daily = new BroadMarketDailyTurnover();
            daily.setSource(STEAMDT);
            daily.setStatDate(date);
            daily.setFirstTurnover(latest);
            daily.setFirstObservedAt(snapshot.getObservedAt());
            daily.setSnapshotCount(0);
        }
        daily.setLatestTurnover(latest);
        daily.setTurnoverDelta(latest.subtract(Objects.requireNonNullElse(daily.getFirstTurnover(), latest))
                .max(BigDecimal.ZERO));
        daily.setLatestTradeNum(snapshot.getTodayTradeNum());
        daily.setLatestAddNum(snapshot.getTodayAddNum());
        daily.setLatestAddValuation(snapshot.getTodayAddValuation());
        daily.setLastObservedAt(snapshot.getObservedAt());
        daily.setSnapshotCount(Objects.requireNonNullElse(daily.getSnapshotCount(), 0) + 1);
        dailyTurnoverMapper.upsert(daily);
    }

    private void initializeYesterday(JsonNode data, LocalDateTime observedAt) {
        JsonNode yesterday = data.path("yesterdayStatistics");
        BigDecimal turnover = decimal(yesterday, "turnover");
        if (turnover == null) return;
        LocalDate date = observedAt.toLocalDate().minusDays(1);
        if (dailyTurnoverMapper.selectBySourceDate(STEAMDT, date) != null) return;
        BroadMarketDailyTurnover daily = new BroadMarketDailyTurnover();
        daily.setSource(STEAMDT);
        daily.setStatDate(date);
        daily.setLatestTurnover(turnover);
        daily.setFirstTurnover(turnover);
        daily.setTurnoverDelta(BigDecimal.ZERO);
        daily.setLatestTradeNum(longValue(yesterday, "tradeNum"));
        daily.setLatestAddNum(longValue(yesterday, "addNum"));
        daily.setLatestAddValuation(decimal(yesterday, "addValuation"));
        daily.setFirstObservedAt(observedAt);
        daily.setLastObservedAt(observedAt);
        daily.setSnapshotCount(1);
        dailyTurnoverMapper.upsert(daily);
    }

    /**
     * {@inheritDoc}
     * <p>优先读最新 SteamDT 快照与昨日日汇总，并附加/刷新 CSQAQ 指数缓存。</p>
     */
    @Override
    public BroadMarketOverviewVO getOverview() {
        BroadMarketStatSnapshot snapshot = snapshotMapper.selectLatest(STEAMDT);
        BroadMarketOverviewVO result = new BroadMarketOverviewVO();
        if (snapshot == null) return result;
        result.setBroadMarketIndex(snapshot.getBroadMarketIndex());
        result.setDiffYesterday(snapshot.getDiffYesterday());
        result.setDiffYesterdayRatio(snapshot.getDiffYesterdayRatio());
        result.setTodayTurnover(snapshot.getTodayTurnover());
        result.setTodayTradeNum(snapshot.getTodayTradeNum());
        result.setTodayAddNum(snapshot.getTodayAddNum());
        result.setTodayAddValuation(snapshot.getTodayAddValuation());
        result.setTodayTradeAmountRatio(snapshot.getTodayTradeAmountRatio());
        result.setTodayTradeVolumeRatio(snapshot.getTodayTradeVolumeRatio());
        result.setTodayAddNumRatio(snapshot.getTodayAddNumRatio());
        result.setTodayAddAmountRatio(snapshot.getTodayAddAmountRatio());
        result.setObservedAt(snapshot.getObservedAt());
        result.setUpstreamUpdateTime(snapshot.getUpstreamUpdateTime());
        result.setRiseFallType(snapshot.getRiseFallType());
        result.setRiseFallDays(snapshot.getRiseFallDays());
        result.setPerformanceScore(snapshot.getPerformanceScore());

        LocalDate yesterday = snapshot.getStatDate() != null
                ? snapshot.getStatDate().minusDays(1)
                : (snapshot.getObservedAt() != null ? snapshot.getObservedAt().toLocalDate().minusDays(1) : null);
        if (yesterday != null) {
            BroadMarketDailyTurnover y = dailyTurnoverMapper.selectBySourceDate(STEAMDT, yesterday);
            if (y != null) {
                result.setYesterdayTurnover(y.getLatestTurnover());
                result.setYesterdayTradeNum(y.getLatestTradeNum());
                result.setYesterdayAddNum(y.getLatestAddNum());
                result.setYesterdayAddValuation(y.getLatestAddValuation());
            }
        }
        result.setCsqaqIndex(loadSteamDtIndexQuote());
        return result;
    }

    /**
     * 拉取 SteamDT 开放平台最新指数并写入 Redis。
     */
    private void syncSteamDtIndexQuote() {
        CsqaqIndexQuoteVO quote = steamDtOpenClient.fetchBroadIndex();
        cacheService.set(CacheKeys.BROAD_MARKET_INDEX, quote, INDEX_CACHE_MINUTES, TimeUnit.MINUTES);
    }

    /**
     * 读取大盘指数：优先 Redis；未命中时同步请求开放平台，避免首页长期空白。
     */
    private CsqaqIndexQuoteVO loadSteamDtIndexQuote() {
        return cacheService.get(CacheKeys.BROAD_MARKET_INDEX, CsqaqIndexQuoteVO.class)
                .orElseGet(this::loadSteamDtIndexQuoteMiss);
    }

    private CsqaqIndexQuoteVO loadSteamDtIndexQuoteMiss() {
        synchronized (indexLoadLock) {
            var cached = cacheService.get(CacheKeys.BROAD_MARKET_INDEX, CsqaqIndexQuoteVO.class);
            if (cached.isPresent()) {
                return cached.get();
            }
            try {
                syncSteamDtIndexQuote();
                return cacheService.get(CacheKeys.BROAD_MARKET_INDEX, CsqaqIndexQuoteVO.class).orElse(null);
            } catch (Exception e) {
                log.warn("同步加载 SteamDT 大盘指数失败: {}", messageOf(e));
                return null;
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public BroadMarketKlineWindowVO getKline(Long indexId, String source, String period, Integer limit, Long beforeMs) {
        String actualSource = source == null || source.isBlank() ? CSQAQ : source.trim().toUpperCase();
        if (!CSQAQ.equals(actualSource) && !STEAMDT_KLINE.equals(actualSource)) {
            throw new IllegalArgumentException("不支持的 K 线来源: " + source);
        }
        String actualPeriod = period == null || period.isBlank() ? "1day" : period;
        List<String> allowed = STEAMDT_KLINE.equals(actualSource) ? STEAMDT_PERIODS : configuredPeriods();
        if (!allowed.contains(actualPeriod)) {
            throw new IllegalArgumentException("不支持的 K 线周期: " + actualPeriod);
        }
        Long actualIndexId = STEAMDT_KLINE.equals(actualSource)
                ? STEAMDT_INDEX_ID
                : (indexId == null ? csqaqProperties.getBroadIndexId() : indexId);
        int window = resolveKlineWindowSize(limit);
        List<BroadMarketKlinePointVO> points = beforeMs == null
                ? klineMapper.selectLatestWindow(actualSource, actualIndexId, actualPeriod, window)
                : klineMapper.selectBeforeWindow(actualSource, actualIndexId, actualPeriod, beforeMs, window);
        points = BroadMarketKlineTime.collapse(actualPeriod, points);
        BroadMarketKlineWindowVO result = new BroadMarketKlineWindowVO();
        result.setPoints(points);
        if (points.isEmpty()) {
            result.setHasMore(false);
            return result;
        }
        Long oldest = points.get(0).getTime();
        result.setHasMore(oldest != null && klineMapper.existsBefore(actualSource, actualIndexId, actualPeriod, oldest) != null);
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BroadMarketKlinePointVO> listCsqaqKlineByDate(LocalDate startDate, LocalDate endDate, String period, int maxPoints) {
        OpenApiTime.requireOrder(startDate, endDate);
        if (period == null || period.isBlank() || !configuredPeriods().contains(period.trim())) {
            throw new IllegalArgumentException("不支持的 K 线类型: " + period);
        }
        int limit = Math.max(1, maxPoints);
        String actualPeriod = period.trim();
        Long indexId = csqaqProperties.getBroadIndexId() == null ? 1L : csqaqProperties.getBroadIndexId();
        long startMs = OpenApiTime.startInclusive(startDate);
        long endMs = OpenApiTime.endInclusive(endDate);
        List<BroadMarketKlinePointVO> points = klineMapper.selectPointsInRange(
                CSQAQ, indexId, actualPeriod, startMs, endMs, limit + 1);
        if (points != null && points.size() > limit) {
            throw new IllegalArgumentException("区间内 K 线超过 " + limit + " 根，请缩小日期");
        }
        return BroadMarketKlineTime.collapse(actualPeriod, points);
    }

    /**
     * 解析 K 线窗口条数：请求值优先，否则配置默认，并限制在最大条数内。
     */
    private int resolveKlineWindowSize(Integer limit) {
        int defaultSize = Math.max(1, broadMarketProperties.getKlineWindowSize());
        int maxSize = Math.max(defaultSize, broadMarketProperties.getKlineWindowMaxSize());
        if (limit == null || limit <= 0) {
            return defaultSize;
        }
        return Math.min(limit, maxSize);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public BroadMarketRefreshVO syncSteamDtKline(String period, LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("请选择同步日期区间");
        }
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("开始日期不能晚于结束日期");
        }
        if (period == null || !STEAMDT_PERIODS.contains(period)) {
            throw new IllegalArgumentException("不支持的 SteamDT K 线周期: " + period);
        }
        long startMs = startDate.atStartOfDay(ZONE).toInstant().toEpochMilli();
        long endMs = endDate.plusDays(1).atStartOfDay(ZONE).toInstant().toEpochMilli() - 1;
        LocalDateTime startedAt = now();
        int rows = syncSteamDt(period, startMs, endMs, false);
        BroadMarketRefreshVO result = new BroadMarketRefreshVO();
        result.setLastRefreshedAt(startedAt);
        result.setMessage("已同步 SteamDT " + period + " " + rows + " 根");
        result.setSummaryOk(true);
        result.setIndexOk(true);
        result.setKlineOk(true);
        result.setKlineSuccessCount(1);
        result.setKlineTotalCount(1);
        return result;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BroadMarketTurnoverVO> getTurnover(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("成交额开始日期不能晚于结束日期");
        }
        return dailyTurnoverMapper.selectByDateRange(startDate, endDate);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BroadMarketDataStatusVO> getStatuses() {
        List<BroadMarketDataStatusVO> statuses = new ArrayList<>();
        statuses.add(status(STEAMDT, SUMMARY, null));
        for (String period : STEAMDT_PERIODS) {
            statuses.add(status(STEAMDT_KLINE, KLINE, period));
        }
        for (String period : configuredPeriods()) {
            statuses.add(status(CSQAQ, KLINE, period));
        }
        return statuses;
    }

    private BroadMarketDataStatusVO status(String source, String dataset, String period) {
        BroadMarketSyncLog attempt = syncLogMapper.selectLatestAttempt(source, dataset, period);
        BroadMarketSyncLog success = syncLogMapper.selectLatestSuccess(source, dataset, period);
        BroadMarketDataStatusVO result = new BroadMarketDataStatusVO();
        result.setSource(source);
        result.setDataset(dataset);
        result.setPeriod(period);
        result.setLastAttemptAt(attempt == null ? null : attempt.getFinishedAt());
        result.setLastSuccessAt(success == null ? null : success.getFinishedAt());
        result.setLastError(attempt != null && !Objects.equals(attempt.getSuccess(), 1)
                ? attempt.getErrorMessage() : null);
        result.setStale(success == null || success.getFinishedAt() == null
                || success.getFinishedAt().isBefore(now().minusMinutes(90)));
        return result;
    }

    private BroadMarketSyncLog beginLog(String source, String dataset, String period,
                                        String requestUrl, String params) {
        BroadMarketSyncLog record = new BroadMarketSyncLog();
        record.setSource(source);
        record.setDataset(dataset);
        record.setPeriod(period);
        record.setRequestUrl(requestUrl);
        record.setRequestParams(params);
        record.setRequestedAt(now());
        record.setSuccess(0);
        record.setCreateTime(now());
        syncLogMapper.insert(record);
        return record;
    }

    private void finishSuccess(BroadMarketSyncLog record, Integer httpStatus, String body, int rowCount) {
        finishSuccess(record, httpStatus, body, rowCount, true);
    }

    /**
     * @param storePayloadJson 是否在 hash 变化时写入完整 payload；差量默认同步不写，避免日志膨胀
     */
    private void finishSuccess(BroadMarketSyncLog record, Integer httpStatus, String body,
                               int rowCount, boolean storePayloadJson) {
        record.setFinishedAt(now());
        record.setHttpStatus(httpStatus);
        record.setSuccess(1);
        record.setPayloadHash(hash(body));
        if (storePayloadJson) {
            String previousHash = syncLogMapper.selectLatestPayloadHash(
                    record.getSource(), record.getDataset(), record.getPeriod());
            if (!Objects.equals(record.getPayloadHash(), previousHash)) {
                record.setPayloadJson(body);
            }
        }
        record.setRowCount(rowCount);
        syncLogMapper.updateById(record);
    }

    private void finishFailure(BroadMarketSyncLog record, Integer httpStatus,
                               String errorCode, String errorMessage) {
        record.setFinishedAt(now());
        record.setHttpStatus(httpStatus);
        record.setSuccess(0);
        record.setErrorCode(errorCode);
        record.setErrorMessage(errorMessage);
        syncLogMapper.updateById(record);
    }

    private void purgeExpiredPayloads(LocalDateTime referenceTime) {
        int days = Math.max(1, broadMarketProperties.getRawPayloadRetentionDays());
        try {
            syncLogMapper.clearExpiredPayloads(referenceTime.minusDays(days));
        } catch (Exception e) {
            log.warn("清理过期大盘原始响应失败: {}", messageOf(e));
        }
    }

    private List<String> configuredPeriods() {
        if (csqaqProperties.getBroadKlinePeriods() == null || csqaqProperties.getBroadKlinePeriods().isEmpty()) {
            return List.of("1hour", "4hour", "1day", "7day");
        }
        return csqaqProperties.getBroadKlinePeriods().stream()
                .filter(Objects::nonNull).filter(period -> !period.isBlank()).distinct().toList();
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZONE);
    }

    private String messageOf(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private String text(JsonNode parent, String field) {
        JsonNode node = parent.path(field);
        return node.isMissingNode() || node.isNull() ? null : node.asText();
    }

    private Integer intValue(JsonNode parent, String field) {
        JsonNode node = parent.path(field);
        return node.isMissingNode() || node.isNull() ? null : node.asInt();
    }

    private Long longValue(JsonNode parent, String field) {
        JsonNode node = parent.path(field);
        if (node.isMissingNode() || node.isNull() || node.asText().isBlank()) return null;
        return node.asLong();
    }

    private BigDecimal decimal(JsonNode parent, String field) {
        JsonNode node = parent.path(field);
        if (node.isMissingNode() || node.isNull() || node.asText().isBlank()) return null;
        try {
            return node.isNumber() ? node.decimalValue() : new BigDecimal(node.asText());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 计算同步响应体 SHA-256 十六进制摘要，供去重与排障。
     * @param body 原始响应，可空
     * @return 摘要十六进制字符串；body 为 null 时返回 null
     */
    /**
     * 读冷热缓存并按时间戳合并。热数据覆盖同一时刻。任一 key 不存在时从库重建两段。
     */
    private List<BroadMarketKlinePointVO> loadCachedKline(String source, Long indexId, String period) {
        String coldKey = CacheKeys.broadMarketKlineCold(source, period);
        String hotKey = CacheKeys.broadMarketKlineHot(source, period);
        var cold = cacheService.get(coldKey, KLINE_LIST);
        var hot = cacheService.get(hotKey, KLINE_LIST);
        if (cold.isEmpty() || hot.isEmpty()) {
            rebuildKlineCache(source, indexId, period);
            cold = cacheService.get(coldKey, KLINE_LIST);
            hot = cacheService.get(hotKey, KLINE_LIST);
        }
        Map<Long, BroadMarketKlinePointVO> merged = new LinkedHashMap<>();
        putKlinePoints(merged, cold.orElse(List.of()));
        putKlinePoints(merged, hot.orElse(List.of()));
        List<BroadMarketKlinePointVO> points = new ArrayList<>(merged.values());
        points.sort(Comparator.comparing(BroadMarketKlinePointVO::getTime, Comparator.nullsLast(Long::compareTo)));
        return points;
    }

    /**
     * 用库中全量点按当前热窗口切成冷热两段并覆盖写入 Redis。
     */
    private void rebuildKlineCache(String source, Long indexId, String period) {
        List<BroadMarketKlinePointVO> all = klineMapper.selectPoints(source, indexId, period, null);
        long cutoff = incrementalCutoffMs(period);
        List<BroadMarketKlinePointVO> cold = new ArrayList<>();
        List<BroadMarketKlinePointVO> hot = new ArrayList<>();
        for (BroadMarketKlinePointVO point : all) {
            if (point.getTime() == null) {
                continue;
            }
            if (point.getTime() < cutoff) {
                cold.add(point);
            } else {
                hot.add(point);
            }
        }
        cacheService.setPersistent(CacheKeys.broadMarketKlineCold(source, period), cold);
        cacheService.setPersistent(CacheKeys.broadMarketKlineHot(source, period), hot);
    }

    /**
     * 差量同步后只重写热缓存，并把已经滑出窗口、冷缓存里还没有的点追加进冷缓存。
     * 冷缓存不存在时改为整段重建。
     */
    private void refreshHotKlineCache(String source, Long indexId, String period) {
        String coldKey = CacheKeys.broadMarketKlineCold(source, period);
        var cachedCold = cacheService.get(coldKey, KLINE_LIST);
        if (cachedCold.isEmpty()) {
            rebuildKlineCache(source, indexId, period);
            return;
        }
        long cutoff = incrementalCutoffMs(period);
        long coldMax = 0L;
        for (BroadMarketKlinePointVO point : cachedCold.get()) {
            if (point.getTime() != null && point.getTime() > coldMax) {
                coldMax = point.getTime();
            }
        }
        if (coldMax < cutoff) {
            List<BroadMarketKlinePointVO> sealed = klineMapper.selectPointsBetween(source, indexId, period, coldMax, cutoff);
            if (CollUtil.isNotEmpty(sealed)) {
                Map<Long, BroadMarketKlinePointVO> byTime = new LinkedHashMap<>();
                putKlinePoints(byTime, cachedCold.get());
                putKlinePoints(byTime, sealed);
                List<BroadMarketKlinePointVO> cold = new ArrayList<>(byTime.values());
                cold.sort(Comparator.comparing(BroadMarketKlinePointVO::getTime));
                cacheService.setPersistent(coldKey, cold);
            }
        }
        List<BroadMarketKlinePointVO> hot = klineMapper.selectPointsFrom(source, indexId, period, cutoff);
        cacheService.setPersistent(CacheKeys.broadMarketKlineHot(source, period), hot);
    }

    private void putKlinePoints(Map<Long, BroadMarketKlinePointVO> target, List<BroadMarketKlinePointVO> points) {
        for (BroadMarketKlinePointVO point : points) {
            if (point.getTime() != null) {
                target.put(point.getTime(), point);
            }
        }
    }

    private String hash(String body) {
        if (body == null) {
            return null;
        }
        return DigestUtil.sha256Hex(body);
    }
}
