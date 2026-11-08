package com.csgo.trading.service.monitor.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.client.csqaq.CsqaqApiClient;
import com.csgo.trading.client.csqaq.CsqaqRateLimiter;
import com.csgo.trading.entity.monitor.ItemMonitor;
import com.csgo.trading.mapper.monitor.ItemMonitorMapper;
import com.csgo.trading.service.monitor.MonitorPriceService;
import com.csgo.trading.vo.monitor.ItemMonitorVO;
import com.csgo.trading.vo.monitor.MonitorPriceQuote;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 监控市价与库存市价的共用缓存实现。
 * <p>
 * Hash 大 key 为 {@code cache:monitor:price:{goodId % 10}}，小 key 为 goodId 字符串。
 * value 为 {@code 价格|写入时间毫秒}，超过 {@link CacheKeys#MONITOR_PRICE_TTL_MINUTES} 分钟视为未命中。
 * 回源和定时刷新都按出售价接口上限拆批，每批最多 50 个英文名。
 * 回源走现有 CSQAQ 按英文名查价接口，并先经过全局限流，避免和队列消费者抢额度。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MonitorPriceServiceImpl implements MonitorPriceService {

    private static final int PRICE_BATCH_SIZE = 50;
    private static final long REFRESH_LOCK_SECONDS = 90L;
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    private final StringRedisTemplate redisTemplate;
    private final ItemMonitorMapper itemMonitorMapper;
    private final CsqaqApiClient csqaqApiClient;
    private final CsqaqRateLimiter csqaqRateLimiter;

    /**
     * 读共用缓存，未命中或超过 10 分钟的饰品回源后回填，再写到视图的 currentPrice。
     * @param items 监控列表
     */
    @Override
    public void attachPrices(List<ItemMonitorVO> items) {
        if (CollUtil.isEmpty(items)) {
            return;
        }
        Map<Integer, String> hashByGoodId = new LinkedHashMap<>();
        for (ItemMonitorVO item : items) {
            if (item.getGoodId() == null || hashByGoodId.containsKey(item.getGoodId())) {
                continue;
            }
            hashByGoodId.put(item.getGoodId(), item.getMarketHashName());
        }
        Map<Integer, MonitorPriceQuote> quotes = loadQuotes(hashByGoodId);
        for (ItemMonitorVO item : items) {
            if (item.getGoodId() == null) {
                continue;
            }
            MonitorPriceQuote quote = quotes.get(item.getGoodId());
            if (quote != null) {
                item.setCurrentPrice(quote.getPrice());
            }
        }
    }

    /**
     * 先读 10 分钟内的缓存，缺的按英文名回源并写入同一 Hash，供库存列表拼接价格。
     * @param hashByGoodId key 为 goodId，value 为 marketHashName
     * @return 当前有效报价
     */
    @Override
    public Map<Integer, MonitorPriceQuote> loadQuotes(Map<Integer, String> hashByGoodId) {
        Map<Integer, MonitorPriceQuote> quotes = new HashMap<>();
        if (CollUtil.isEmpty(hashByGoodId)) {
            return quotes;
        }
        quotes.putAll(readCache(hashByGoodId.keySet()));
        List<Integer> misses = new ArrayList<>();
        for (Map.Entry<Integer, String> entry : hashByGoodId.entrySet()) {
            if (quotes.containsKey(entry.getKey()) || StrUtil.isBlank(entry.getValue())) {
                continue;
            }
            misses.add(entry.getKey());
        }
        if (CollUtil.isEmpty(misses)) {
            return quotes;
        }
        try {
            quotes.putAll(loadFromApi(pickHashes(hashByGoodId, misses)).quotes);
        } catch (Exception e) {
            log.warn("监控市价回源失败: {}", e.getMessage());
        }
        return quotes;
    }

    /**
     * 不看缓存是否还在有效期，直接回源并覆盖共用缓存。全部失败时抛给库存刷新接口。
     * @param hashByGoodId key 为 goodId，value 为 marketHashName
     * @return 本次写入的报价
     */
    @Override
    public Map<Integer, MonitorPriceQuote> refreshQuotes(Map<Integer, String> hashByGoodId) {
        if (CollUtil.isEmpty(hashByGoodId)) {
            return new HashMap<>();
        }
        LoadStat stat = loadFromApi(hashByGoodId);
        if (stat.quotes.isEmpty() && stat.failedBatches > 0) {
            throw new RuntimeException("市价刷新失败，请稍后重试");
        }
        return stat.quotes;
    }

    /**
     * 全量刷新监控表里出现过的饰品价格。上一轮未结束时直接跳过。
     * 出售价接口单次最多 50 条，这里按英文名拆批查询并逐批写入缓存，有效期 10 分钟。
     * @return 刷新摘要
     */
    @Override
    public String refreshMaintainedPrices() {
        String token = UUID.randomUUID().toString();
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(
                CacheKeys.MONITOR_PRICE_REFRESH_LOCK, token, REFRESH_LOCK_SECONDS, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(locked)) {
            return "上一轮监控市价刷新尚未结束，已跳过";
        }
        try {
            Map<Integer, String> hashByGoodId = loadMaintainedHashes();
            if (hashByGoodId.isEmpty()) {
                return "没有需要刷新的监控饰品";
            }
            LoadStat stat = loadFromApi(hashByGoodId);
            if (stat.quotes.isEmpty() && stat.failedBatches > 0) {
                throw new RuntimeException("监控市价刷新失败");
            }
            if (stat.failedBatches > 0) {
                return "监控市价已更新 " + stat.quotes.size() + " 个，失败批次 " + stat.failedBatches;
            }
            return "监控市价已更新 " + stat.quotes.size() + " 个";
        } finally {
            String current = redisTemplate.opsForValue().get(CacheKeys.MONITOR_PRICE_REFRESH_LOCK);
            if (token.equals(current)) {
                redisTemplate.delete(CacheKeys.MONITOR_PRICE_REFRESH_LOCK);
            }
        }
    }

    /**
     * 读取监控表中的 goodId 与英文名，同一 goodId 只保留一条。
     * @return key 为 goodId，value 为 marketHashName
     */
    private Map<Integer, String> loadMaintainedHashes() {
        List<ItemMonitor> rows = itemMonitorMapper.selectList(new LambdaQueryWrapper<ItemMonitor>()
                .select(ItemMonitor::getGoodId, ItemMonitor::getMarketHashName)
                .isNotNull(ItemMonitor::getGoodId)
                .isNotNull(ItemMonitor::getMarketHashName));
        Map<Integer, String> hashByGoodId = new LinkedHashMap<>();
        if (CollUtil.isEmpty(rows)) {
            return hashByGoodId;
        }
        for (ItemMonitor row : rows) {
            if (row.getGoodId() == null || StrUtil.isBlank(row.getMarketHashName())) {
                continue;
            }
            hashByGoodId.putIfAbsent(row.getGoodId(), row.getMarketHashName());
        }
        return hashByGoodId;
    }

    /**
     * 按 Hash 分片读取仍在 10 分钟内的价格。缺字段、旧格式或已过期视为未命中。
     * @param goodIds 要读取的 goodId
     * @return 命中的报价
     */
    private Map<Integer, MonitorPriceQuote> readCache(Iterable<Integer> goodIds) {
        Map<Integer, List<Integer>> grouped = groupByBucket(goodIds);
        Map<Integer, MonitorPriceQuote> quotes = new HashMap<>();
        for (Map.Entry<Integer, List<Integer>> entry : grouped.entrySet()) {
            List<Integer> ids = entry.getValue();
            List<Object> fields = new ArrayList<>(ids.size());
            for (Integer id : ids) {
                fields.add(String.valueOf(id));
            }
            String bucket = CacheKeys.monitorPriceBucket(ids.get(0));
            List<Object> values = redisTemplate.opsForHash().multiGet(bucket, fields);
            if (values == null) {
                continue;
            }
            for (int i = 0; i < ids.size(); i++) {
                Object raw = i < values.size() ? values.get(i) : null;
                MonitorPriceQuote quote = parseQuote(raw);
                if (quote != null) {
                    quotes.put(ids.get(i), quote);
                }
            }
        }
        return quotes;
    }

    /**
     * 把价格写入对应的 Hash 分片，并带上写入时间。分片键的过期时间重置为 10 分钟。
     * @param prices key 为 goodId
     * @return 实际写入的报价
     */
    private Map<Integer, MonitorPriceQuote> writeCache(Map<Integer, BigDecimal> prices) {
        Map<Integer, MonitorPriceQuote> quotes = new HashMap<>();
        if (CollUtil.isEmpty(prices)) {
            return quotes;
        }
        long now = System.currentTimeMillis();
        LocalDateTime updatedAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(now), SHANGHAI);
        Map<String, Map<String, String>> buckets = new HashMap<>();
        for (Map.Entry<Integer, BigDecimal> entry : prices.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) {
                continue;
            }
            String bucket = CacheKeys.monitorPriceBucket(entry.getKey());
            buckets.computeIfAbsent(bucket, key -> new HashMap<>())
                    .put(String.valueOf(entry.getKey()), entry.getValue().toPlainString() + "|" + now);
            MonitorPriceQuote quote = new MonitorPriceQuote();
            quote.setPrice(entry.getValue());
            quote.setUpdatedAt(updatedAt);
            quotes.put(entry.getKey(), quote);
        }
        for (Map.Entry<String, Map<String, String>> entry : buckets.entrySet()) {
            redisTemplate.opsForHash().putAll(entry.getKey(), entry.getValue());
            redisTemplate.expire(entry.getKey(), CacheKeys.MONITOR_PRICE_TTL_MINUTES, TimeUnit.MINUTES);
        }
        return quotes;
    }

    /**
     * 按英文名批量查价，并把结果映射回 goodId。出售价接口单次最多 50 条，这里按批查询并逐批写入缓存。
     * 单批失败只记失败次数，已成功的批次仍然返回。
     * @param hashByGoodId 本批 goodId 与英文名
     * @return 查到的报价和失败批次数
     */
    private LoadStat loadFromApi(Map<Integer, String> hashByGoodId) {
        LoadStat stat = new LoadStat();
        List<Map<Integer, String>> batches = splitHashBatches(hashByGoodId);
        int batchNo = 0;
        for (Map<Integer, String> batch : batches) {
            batchNo++;
            try {
                log.info("监控市价分批查询 batch={}/{} size={}", batchNo, batches.size(), batch.size());
                stat.quotes.putAll(writeCache(loadOneBatch(batch)));
            } catch (Exception e) {
                stat.failedBatches++;
                log.warn("监控市价批次刷新失败 batch={} size={} error={}", batchNo, batch.size(), e.getMessage());
            }
        }
        return stat;
    }

    /**
     * 把饰品按不重复的英文名切成每批最多 50 条，保证一次 HTTP 不超过出售价接口上限。
     * @param hashByGoodId goodId 与英文名
     * @return 分批后的映射，每批的英文名数量不超过 50
     */
    private List<Map<Integer, String>> splitHashBatches(Map<Integer, String> hashByGoodId) {
        List<Map<Integer, String>> batches = new ArrayList<>();
        Map<Integer, String> current = new LinkedHashMap<>();
        Set<String> hashes = new HashSet<>();
        if (CollUtil.isEmpty(hashByGoodId)) {
            return batches;
        }
        for (Map.Entry<Integer, String> entry : hashByGoodId.entrySet()) {
            if (entry.getKey() == null || StrUtil.isBlank(entry.getValue())) {
                continue;
            }
            if (!hashes.contains(entry.getValue()) && hashes.size() >= PRICE_BATCH_SIZE) {
                batches.add(current);
                current = new LinkedHashMap<>();
                hashes = new HashSet<>();
            }
            current.put(entry.getKey(), entry.getValue());
            hashes.add(entry.getValue());
        }
        if (!current.isEmpty()) {
            batches.add(current);
        }
        return batches;
    }

    /**
     * 查询一批不超过 50 个英文名的出售价。
     * @param hashByGoodId 本批 goodId 与英文名
     * @return 查到的价格
     */
    private Map<Integer, BigDecimal> loadOneBatch(Map<Integer, String> hashByGoodId) {
        Map<String, List<Integer>> goodsByHash = new LinkedHashMap<>();
        Map<String, String> hashByLower = new HashMap<>();
        for (Map.Entry<Integer, String> entry : hashByGoodId.entrySet()) {
            if (entry.getKey() == null || StrUtil.isBlank(entry.getValue())) {
                continue;
            }
            goodsByHash.computeIfAbsent(entry.getValue(), key -> new ArrayList<>()).add(entry.getKey());
            hashByLower.putIfAbsent(entry.getValue().toLowerCase(), entry.getValue());
        }
        Map<Integer, BigDecimal> result = new HashMap<>();
        if (goodsByHash.isEmpty()) {
            return result;
        }
        if (goodsByHash.size() > PRICE_BATCH_SIZE) {
            throw new IllegalStateException("批量查询出售价格单次最多 50 条");
        }
        csqaqRateLimiter.acquire();
        Map<String, BigDecimal> prices = csqaqApiClient.fetchPricesByHashNames(new ArrayList<>(goodsByHash.keySet()));
        if (CollUtil.isEmpty(prices)) {
            return result;
        }
        for (Map.Entry<String, BigDecimal> priceEntry : prices.entrySet()) {
            List<Integer> goodIds = goodsByHash.get(priceEntry.getKey());
            if (goodIds == null && priceEntry.getKey() != null) {
                String canonical = hashByLower.get(priceEntry.getKey().toLowerCase());
                if (canonical != null) {
                    goodIds = goodsByHash.get(canonical);
                }
            }
            if (goodIds == null || priceEntry.getValue() == null) {
                continue;
            }
            for (Integer goodId : goodIds) {
                result.put(goodId, priceEntry.getValue());
            }
        }
        return result;
    }

    /**
     * 从总表中取出指定 goodId 的英文名。
     * @param hashByGoodId 全量映射
     * @param goodIds 需要的 goodId
     * @return 子集
     */
    private Map<Integer, String> pickHashes(Map<Integer, String> hashByGoodId, List<Integer> goodIds) {
        Map<Integer, String> picked = new LinkedHashMap<>();
        for (Integer goodId : goodIds) {
            String hash = hashByGoodId.get(goodId);
            if (StrUtil.isNotBlank(hash)) {
                picked.put(goodId, hash);
            }
        }
        return picked;
    }

    /**
     * 按 goodId % 10 分组，便于一次 multiGet 一个 Hash。
     * @param goodIds goodId 集合
     * @return key 为分片号
     */
    private Map<Integer, List<Integer>> groupByBucket(Iterable<Integer> goodIds) {
        Map<Integer, List<Integer>> grouped = new LinkedHashMap<>();
        for (Integer goodId : goodIds) {
            if (goodId == null) {
                continue;
            }
            grouped.computeIfAbsent(Math.floorMod(goodId, 10), key -> new ArrayList<>()).add(goodId);
        }
        return grouped;
    }

    /**
     * 解析 Hash 中的 {@code 价格|写入时间毫秒}。没有时间、已超过 10 分钟或不是数字时返回 null。
     * @param raw Redis 返回值
     * @return 仍有效的报价；过期或非法时返回 null
     */
    private MonitorPriceQuote parseQuote(Object raw) {
        if (raw == null) {
            return null;
        }
        String text = String.valueOf(raw).trim();
        int split = text.lastIndexOf('|');
        if (split <= 0 || split >= text.length() - 1) {
            return null;
        }
        BigDecimal price;
        long cachedAt;
        try {
            price = new BigDecimal(text.substring(0, split));
            cachedAt = Long.parseLong(text.substring(split + 1));
        } catch (NumberFormatException e) {
            return null;
        }
        long ttlMillis = CacheKeys.MONITOR_PRICE_TTL_MINUTES * 60_000L;
        if (System.currentTimeMillis() - cachedAt >= ttlMillis) {
            return null;
        }
        MonitorPriceQuote quote = new MonitorPriceQuote();
        quote.setPrice(price);
        quote.setUpdatedAt(LocalDateTime.ofInstant(Instant.ofEpochMilli(cachedAt), SHANGHAI));
        return quote;
    }

    /**
     * 一次分批回源的结果：成功写入的报价，以及失败的批次数。
     */
    private static final class LoadStat {
        private final Map<Integer, MonitorPriceQuote> quotes = new HashMap<>();
        private int failedBatches;
    }
}
