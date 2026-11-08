package com.csgo.trading.cache;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存统一读写服务。
 * 封装 JSON 序列化/反序列化、TTL 管理、模式批量删除等常用操作。
 * 读取失败时自动删除脏数据并返回 empty，避免反序列化异常导致缓存永久不可用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisCacheService {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 从 Redis 读取缓存并按指定 Class 类型反序列化。
     * key 不存在或值为 blank 时返回 {@link Optional#empty()}。
     * 反序列化异常时记录警告、删除脏 key 并返回 empty，实现自愈式缓存清理。
     * @param key  Redis 缓存键
     * @param type 目标 Java 类型 Class
     * @param <T>  泛型类型参数
     * @return 反序列化后的对象，未命中或失败时为 empty
     */
    public <T> Optional<T> get(String key, Class<T> type) {
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, type));
        } catch (Exception e) {
            log.warn("Redis 读取缓存失败 key={}: {}", key, e.getMessage());
            delete(key);
            return Optional.empty();
        }
    }

    /**
     * 从 Redis 读取缓存并按 {@link TypeReference} 反序列化复杂泛型类型。
     * 适用于 {@code List<T>}、{@code Map<K,V>} 等无法通过 Class 直接指定的泛型结构。
     * 失败处理策略与 {@link #get(String, Class)} 相同：删脏数据并返回 empty。
     * @param key     Redis 缓存键
     * @param typeRef Jackson 泛型类型引用，如 {@code new TypeReference<List<ItemVO>>(){}}
     * @param <T>     泛型类型参数
     * @return 反序列化后的对象，未命中或失败时为 empty
     */
    public <T> Optional<T> get(String key, TypeReference<T> typeRef) {
        try {
            String json = redisTemplate.opsForValue().get(key);
            if (json == null || json.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(json, typeRef));
        } catch (Exception e) {
            log.warn("Redis 读取缓存失败 key={}: {}", key, e.getMessage());
            delete(key);
            return Optional.empty();
        }
    }

    /**
     * 将对象序列化为 JSON 并写入 Redis，同时设置过期时间。
     * 适用于分类树、搜索建议等有明确 TTL 需求的缓存场景。
     * 写入失败仅记录警告日志，不抛出异常，避免缓存故障影响主业务流程。
     * @param key   Redis 缓存键
     * @param value 待缓存的对象，将经 ObjectMapper 序列化为 JSON 字符串
     * @param ttl   过期时长数值
     * @param unit  过期时长单位，如 {@link TimeUnit#HOURS}
     */
    public void set(String key, Object value, long ttl, TimeUnit unit) {
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl, unit);
        } catch (Exception e) {
            log.warn("Redis 写入缓存失败 key={}: {}", key, e.getMessage());
        }
    }

    /**
     * 将对象序列化为 JSON 并永久写入 Redis（不设置 TTL）。
     * 适用于目录全量数据等需长期驻留、通过主动 evict 刷新的缓存。
     * 写入失败仅记录警告日志，不中断主流程。
     * @param key   Redis 缓存键
     * @param value 待缓存的对象
     */
    public void setPersistent(String key, Object value) {
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value));
        } catch (Exception e) {
            log.warn("Redis 写入缓存失败 key={}: {}", key, e.getMessage());
        }
    }

    /**
     * 判断指定 Redis 键是否存在。
     * 内部调用 {@code hasKey} 并与 {@code Boolean.TRUE} 比较，避免 NPE。
     * @param key Redis 缓存键
     * @return {@code true} 表示 key 存在，{@code false} 表示不存在
     */
    public boolean exists(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * 获取指定 Redis 键的剩余存活时间（秒）。
     * key 不存在返回 -2，永不过期返回 -1，正常 TTL 返回正整数秒数。
     * 可用于缓存监控或判断预热数据是否即将过期。
     * @param key Redis 缓存键
     * @return 剩余 TTL（秒），语义同 Redis TTL 命令
     */
    public Long getTtlSeconds(String key) {
        Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        return ttl == null ? -2L : ttl;
    }

    /**
     * 删除单个 Redis 缓存键。
     * 适用于精确失效某个饰品详情或用户盈亏快照等单 key 场景。
     * @param key 待删除的 Redis 缓存键
     */
    public void delete(String key) {
        redisTemplate.delete(key);
    }

    /**
     * 按 glob 模式扫描匹配的 Redis 键，不执行删除。
     * 使用 SCAN 命令（count=200）避免 KEYS 命令阻塞 Redis 主线程。
     *
     * @param pattern Redis key 匹配模式，如 {@code cache:catalog:market:*}
     * @return 匹配到的 key 列表
     */
    public List<String> scanKeys(String pattern) {
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(200).build();
        List<String> keys = new ArrayList<>();
        try (Cursor<String> cursor = redisTemplate.scan(options)) {
            while (cursor.hasNext()) {
                keys.add(cursor.next());
            }
        }
        return keys;
    }

    /**
     * 按 glob 模式扫描并批量删除匹配的 Redis 键。
     * 使用 SCAN 命令（count=200）避免 KEYS 命令阻塞 Redis 主线程。
     * 适用于按前缀失效一类缓存，如所有搜索建议或盈亏日快照。
     * @param pattern Redis key 匹配模式，如 {@code cache:market:suggest:*}
     */
    public void deleteByPattern(String pattern) {
        List<String> keys = scanKeys(pattern);
        if (!keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    /**
     * 失效所有分类相关缓存，包括分类树与二级分类列表。
     * 删除固定 key {@link CacheKeys#CATEGORY_TREE} 及 {@link CacheKeys#CATEGORY_PATTERN} 匹配的所有键。
     * 在分类数据变更（增删改）后调用，确保前端获取最新分类结构。
     */
    public void evictCategoryCache() {
        delete(CacheKeys.CATEGORY_TREE);
        deleteByPattern(CacheKeys.CATEGORY_PATTERN);
    }

    /**
     * 失效所有饰品市场相关缓存，包括单品详情与搜索建议。
     * 按 {@link CacheKeys#MARKET_GOOD_PATTERN} 和 {@link CacheKeys#MARKET_SUGGEST_PATTERN} 批量删除。
     * 在饰品目录批量更新或价格同步后调用。
     */
    public void evictMarketCache() {
        deleteByPattern(CacheKeys.MARKET_GOOD_PATTERN);
        deleteByPattern(CacheKeys.MARKET_SUGGEST_PATTERN);
    }

    /**
     * 失效全部目录相关缓存，涵盖预热数据、分类树及市场缓存。
     * 依次清除 catalog 固定 key、分类缓存和市场缓存，是最彻底的目录缓存刷新操作。
     * 在目录全量导入或管理员手动刷新缓存时调用。
     */
    public void evictCatalogCache() {
        deleteByPattern(CacheKeys.CATALOG_MARKET_PATTERN);
        deleteByPattern(CacheKeys.CATALOG_CATEGORY_TREE_PATTERN);
        delete(CacheKeys.CATALOG_CATEGORY_L1_ALL);
        delete(CacheKeys.CATALOG_META);
        delete(CacheKeys.CATALOG_CATEGORY_TREE);
        delete(CacheKeys.CATALOG_MARKET_ALL);
        evictCategoryCache();
        evictMarketCache();
    }

    /**
     * 失效所有用户的每日已实现盈亏快照缓存。
     * 按 {@link CacheKeys#PROFIT_DAILY_PATTERN} 模式批量删除。
     * 在盈亏汇总定时任务执行完毕或交易数据修正后调用。
     */
    public void evictProfitDailyCache() {
        deleteByPattern(CacheKeys.PROFIT_DAILY_PATTERN);
    }

    /**
     * 失效所有用户的每日库存浮盈快照缓存。
     * 按 {@link CacheKeys#UNREALIZED_DAILY_PATTERN} 模式批量删除。
     * 在浮盈日结任务执行完毕或库存数据变更后调用。
     */
    public void evictUnrealizedDailyCache() {
        deleteByPattern(CacheKeys.UNREALIZED_DAILY_PATTERN);
    }

    /**
     * 失效指定用户的库存浮盈日快照缓存。
     * 仅删除该 userId 对应的单个 key，不影响其他用户数据。
     * userId 为 null 时不执行任何操作。
     * @param userId 目标用户 ID
     */
    public void evictUnrealizedDaily(Long userId) {
        if (userId != null) {
            delete(CacheKeys.unrealizedDaily(userId));
        }
    }

    /**
     * 失效指定饰品的详情缓存，并清除所有搜索建议缓存。
     * 单品更新后调用，确保下次查询获取最新数据；同时失效 suggest 是因关键词结果可能包含该饰品。
     * goodId 为 null 时仅清除搜索建议缓存。
     * @param goodId CSQAQ 饰品 ID，可为 null
     */
    public void evictMarketGood(Integer goodId) {
        if (goodId != null) {
            delete(CacheKeys.marketGood(goodId));
        }
        deleteByPattern(CacheKeys.MARKET_SUGGEST_PATTERN);
    }
}
