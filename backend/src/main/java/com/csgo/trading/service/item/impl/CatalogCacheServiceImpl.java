package com.csgo.trading.service.item.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.dto.item.MarketItemSearchDTO;
import com.csgo.trading.entity.item.ItemCategory;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.mapper.item.ItemCategoryMapper;
import com.csgo.trading.mapper.item.MarketItemMapper;
import com.csgo.trading.service.item.CatalogCacheService;
import com.csgo.trading.vo.item.CatalogCacheMetaVO;
import com.csgo.trading.vo.item.ItemCategoryVO;
import com.csgo.trading.vo.item.MarketItemVO;
import com.csgo.trading.vo.system.CacheStatusVO;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 饰品目录与分类 Redis/内存双层缓存实现，支撑购入页毫秒级联想搜索。
 * Redis 键按 categoryL2Id 分片：CATALOG_MARKET_PATTERN、CATALOG_CATEGORY_TREE_PATTERN；
 * 进程内 localMarketIndex 避免重复反序列化大列表。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogCacheServiceImpl implements CatalogCacheService {

    private static final TypeReference<List<MarketItemSearchDTO>> MARKET_SHARD_TYPE =
            new TypeReference<>() {};
    private static final TypeReference<List<ItemCategoryVO>> CATEGORY_LIST_TYPE =
            new TypeReference<>() {};

    private volatile List<MarketItemSearchDTO> localMarketIndex = List.of();
    /** 进程内分类树，避免每次请求对远程 Redis 做 SCAN + N 次 GET。 */
    private volatile List<ItemCategoryVO> localCategoryTree = List.of();

    private final ItemCategoryMapper itemCategoryMapper;
    private final MarketItemMapper marketItemMapper;
    private final RedisCacheService cacheService;

    /**
     * 依次预热分类树与全量启用饰品目录索引。
     */
    @Override
    public void warmAll() {
        warmCategories();
        warmMarketCatalog();
    }

    /**
     * 从 DB 加载分类树，按 L2 分片写入 Redis，更新 CATALOG_META 分类计数与时间。
     */
    @Override
    public void warmCategories() {
        List<ItemCategoryVO> tree = loadCategoryTreeFromDb();

        List<ItemCategoryVO> l1Only = tree.stream().map(this::copyCategoryWithoutChildren).collect(Collectors.toList());
        cacheService.setPersistent(CacheKeys.CATALOG_CATEGORY_L1_ALL, l1Only);

        Set<String> newL2Keys = new HashSet<>();
        for (ItemCategoryVO root : tree) {
            if (root.getChildren() == null) {
                continue;
            }
            for (ItemCategoryVO l2 : root.getChildren()) {
                String key = CacheKeys.catalogCategoryL2(l2.getId());
                newL2Keys.add(key);
                cacheService.setPersistent(key, l2);
            }
        }
        evictStaleKeys(CacheKeys.CATALOG_CATEGORY_TREE_PATTERN, newL2Keys,
                Set.of(CacheKeys.CATALOG_CATEGORY_L1_ALL));

        cacheService.setPersistent(CacheKeys.CATEGORY_TREE, tree);
        cacheService.delete(CacheKeys.CATALOG_CATEGORY_TREE);
        localCategoryTree = Collections.unmodifiableList(tree);

        CatalogCacheMetaVO meta = getOrCreateMeta();
        meta.setCategoryRefreshedAt(LocalDateTime.now());
        meta.setCategoryCount(countCategories(tree));
        cacheService.setPersistent(CacheKeys.CATALOG_META, meta);
        log.info("分类缓存预热完成: {} 个一级分类, {} 个 L2 分片", tree.size(), newL2Keys.size());
    }

    /**
     * 加载 status=1 的饰品轻量字段列表，按 categoryL2Id 分片写入 Redis 并更新 localMarketIndex。
     */
    @Override
    public void warmMarketCatalog() {
        List<MarketItem> items = marketItemMapper.selectList(
                new LambdaQueryWrapper<MarketItem>()
                        .eq(MarketItem::getStatus, 1)
                        .select(MarketItem::getId, MarketItem::getGoodId, MarketItem::getName,
                                MarketItem::getMarketHashName, MarketItem::getImageUrl,
                                MarketItem::getCategoryL1Id,
                                MarketItem::getCategoryL2Id, MarketItem::getWearLevel, MarketItem::getIsStattrak)
                        .orderByAsc(MarketItem::getGoodId));

        Map<Long, List<MarketItemSearchDTO>> grouped = items.stream()
                .map(this::toSearchDto)
                .collect(Collectors.groupingBy(dto -> dto.getCategoryL2Id() == null ? 0L : dto.getCategoryL2Id()));

        Set<String> newKeys = new HashSet<>();
        for (Map.Entry<Long, List<MarketItemSearchDTO>> entry : grouped.entrySet()) {
            Long l2Id = entry.getKey() == 0L ? null : entry.getKey();
            String key = CacheKeys.catalogMarketByL2(l2Id);
            newKeys.add(key);
            cacheService.setPersistent(key, entry.getValue());
        }
        evictStaleKeys(CacheKeys.CATALOG_MARKET_PATTERN, newKeys, Set.of());

        List<MarketItemSearchDTO> searchList = items.stream().map(this::toSearchDto).collect(Collectors.toList());
        localMarketIndex = Collections.unmodifiableList(searchList);
        cacheService.delete(CacheKeys.CATALOG_MARKET_ALL);

        CatalogCacheMetaVO meta = getOrCreateMeta();
        meta.setMarketRefreshedAt(LocalDateTime.now());
        meta.setMarketCount(searchList.size());
        cacheService.setPersistent(CacheKeys.CATALOG_META, meta);
        log.info("饰品目录缓存预热完成: {} 条, {} 个分片", searchList.size(), newKeys.size());
    }

    /**
     * 清空 localMarketIndex 并 evictCatalogCache 驱逐全部目录相关 Redis 键。
     */
    @Override
    public void clearAll() {
        localMarketIndex = List.of();
        localCategoryTree = List.of();
        cacheService.evictCatalogCache();
    }

    /**
     * 读分类树：进程内存 → Redis 整树 key → L1/L2 分片合并 → DB 预热。
     * 避免远程 Redis 上对每个 L2 分片 SCAN + 逐个 GET（高延迟下可达数秒～超时）。
     *
     * @return 分类树
     */
    @Override
    public List<ItemCategoryVO> getCategoryTree() {
        List<ItemCategoryVO> local = localCategoryTree;
        if (!local.isEmpty()) {
            return local;
        }

        Optional<List<ItemCategoryVO>> fullTree = cacheService.get(CacheKeys.CATEGORY_TREE, CATEGORY_LIST_TYPE);
        if (fullTree.isPresent() && !fullTree.get().isEmpty()) {
            localCategoryTree = Collections.unmodifiableList(fullTree.get());
            return localCategoryTree;
        }

        Optional<List<ItemCategoryVO>> l1Opt = cacheService.get(CacheKeys.CATALOG_CATEGORY_L1_ALL, CATEGORY_LIST_TYPE);
        if (l1Opt.isEmpty()) {
            return loadAndWarmCategories();
        }
        List<ItemCategoryVO> l2Shards = loadL2CategoryShardsFromRedis();
        if (l2Shards.isEmpty() && hasL2CategoriesInDb()) {
            return loadAndWarmCategories();
        }
        List<ItemCategoryVO> merged = mergeCategoryTree(l1Opt.get(), l2Shards);
        if (!merged.isEmpty()) {
            cacheService.setPersistent(CacheKeys.CATEGORY_TREE, merged);
            localCategoryTree = Collections.unmodifiableList(merged);
        }
        return merged;
    }

    /**
     * 获取全量饰品搜索索引：localMarketIndex → Redis 分片合并 → warmMarketCatalog。
     *
     * @return 饰品搜索 DTO 列表
     */
    @Override
    public List<MarketItemSearchDTO> getAllMarketItems() {
        List<MarketItemSearchDTO> local = localMarketIndex;
        if (!local.isEmpty()) {
            return local;
        }
        List<MarketItemSearchDTO> merged = loadMarketShardsFromRedis();
        if (!merged.isEmpty()) {
            localMarketIndex = Collections.unmodifiableList(merged);
            return localMarketIndex;
        }
        warmMarketCatalog();
        return localMarketIndex;
    }

    /**
     * 在内存索引或单分片 Redis 中扫描匹配关键词的饰品，可选二级分类过滤。
     *
     * @param keyword      搜索词，空则返回空列表
     * @param categoryL2Id 二级分类过滤
     * @param limit        最大条数
     * @return 匹配的 MarketItemVO 列表，按名称排序
     */
    @Override
    public List<MarketItemVO> search(String keyword, Long categoryL2Id, int limit) {
        if (keyword == null || keyword.isBlank()) {
            return Collections.emptyList();
        }
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        List<MarketItemSearchDTO> source = resolveSearchSource(categoryL2Id);
        boolean filterByL2 = categoryL2Id != null;

        List<MarketItemSearchDTO> matched = new ArrayList<>();
        for (MarketItemSearchDTO item : source) {
            if (filterByL2 && !categoryL2Id.equals(item.getCategoryL2Id())) {
                continue;
            }
            if (!contains(item.getName(), kw) && !contains(item.getMarketHashName(), kw)) {
                continue;
            }
            matched.add(item);
        }
        matched.sort(Comparator
                .comparingInt((MarketItemSearchDTO item) -> relevanceRank(item, kw))
                .thenComparing(MarketItemSearchDTO::getName, Comparator.nullsLast(String::compareTo)));
        List<MarketItemVO> result = new ArrayList<>(Math.min(limit, matched.size()));
        for (MarketItemSearchDTO item : matched) {
            result.add(toVo(item));
            if (result.size() >= limit) {
                break;
            }
        }
        return result;
    }

    /**
     * 联想相关性：完全匹配 > 前缀匹配 > 皮肤名片段（| 后） > 普通包含。
     */
    private int relevanceRank(MarketItemSearchDTO item, String kw) {
        String name = item.getName() == null ? "" : item.getName().toLowerCase(Locale.ROOT);
        String hash = item.getMarketHashName() == null ? "" : item.getMarketHashName().toLowerCase(Locale.ROOT);
        if (name.equals(kw) || hash.equals(kw)) {
            return 0;
        }
        if (name.startsWith(kw) || hash.startsWith(kw)) {
            return 1;
        }
        int pipe = name.indexOf('|');
        if (pipe >= 0) {
            String skinPart = name.substring(pipe + 1).trim();
            if (skinPart.startsWith(kw) || skinPart.contains(kw)) {
                return 2;
            }
        }
        return 3;
    }

    /**
     * 读 CATALOG_META 元数据。
     *
     * @return 目录缓存元数据 VO
     */
    @Override
    public CatalogCacheMetaVO getMeta() {
        return cacheService.get(CacheKeys.CATALOG_META, CatalogCacheMetaVO.class).orElse(new CatalogCacheMetaVO());
    }

    /**
     * 返回分类树与饰品目录两类缓存的加载状态、条数与刷新时间。
     *
     * @return 两条 CacheStatusVO
     */
    @Override
    public List<CacheStatusVO> getCacheStatusList() {
        CatalogCacheMetaVO meta = getMeta();
        List<CacheStatusVO> list = new ArrayList<>();

        List<String> categoryKeys = cacheService.scanKeys(CacheKeys.CATALOG_CATEGORY_TREE_PATTERN);
        long l2ShardCount = categoryKeys.stream()
                .filter(k -> !CacheKeys.CATALOG_CATEGORY_L1_ALL.equals(k))
                .count();

        CacheStatusVO category = new CacheStatusVO();
        category.setCacheType("category");
        category.setCacheKey(CacheKeys.CATALOG_CATEGORY_TREE_PATTERN);
        category.setLoaded(cacheService.exists(CacheKeys.CATALOG_CATEGORY_L1_ALL));
        category.setItemCount(meta.getCategoryCount() == null ? null : meta.getCategoryCount().longValue());
        category.setLastRefreshAt(meta.getCategoryRefreshedAt());
        category.setDescription("一二级分类树（L1 单键 + L2 分片，共 " + l2ShardCount + " 个 L2 分片）");
        list.add(category);

        List<String> marketKeys = cacheService.scanKeys(CacheKeys.CATALOG_MARKET_PATTERN);

        CacheStatusVO market = new CacheStatusVO();
        market.setCacheType("market");
        market.setCacheKey(CacheKeys.CATALOG_MARKET_PATTERN);
        market.setLoaded(!marketKeys.isEmpty());
        market.setItemCount(meta.getMarketCount() == null ? null : meta.getMarketCount().longValue());
        market.setLastRefreshAt(meta.getMarketRefreshedAt());
        market.setDescription("饰品目录分片（" + marketKeys.size() + " 个分片，输入联想搜索）");
        list.add(market);

        return list;
    }

    /**
     * 按 cacheType 触发 warmCategories、warmMarketCatalog 或 warmAll。
     *
     * @param cacheType category / market / all / catalog
     * @return message 与 meta
     * @throws IllegalArgumentException 不支持的 cacheType
     */
    @Override
    public Map<String, Object> refresh(String cacheType) {
        Map<String, Object> result = new HashMap<>();
        switch (cacheType) {
            case "category" -> {
                warmCategories();
                result.put("message", "分类缓存已刷新");
            }
            case "market" -> {
                warmMarketCatalog();
                result.put("message", "饰品目录缓存已刷新");
            }
            case "all", "catalog" -> {
                warmAll();
                result.put("message", "目录缓存已全部刷新");
            }
            default -> throw new IllegalArgumentException("不支持的缓存类型: " + cacheType);
        }
        result.put("meta", getMeta());
        return result;
    }

    private List<ItemCategoryVO> loadAndWarmCategories() {
        warmCategories();
        List<ItemCategoryVO> local = localCategoryTree;
        if (!local.isEmpty()) {
            return local;
        }
        Optional<List<ItemCategoryVO>> fullTree = cacheService.get(CacheKeys.CATEGORY_TREE, CATEGORY_LIST_TYPE);
        if (fullTree.isPresent() && !fullTree.get().isEmpty()) {
            localCategoryTree = Collections.unmodifiableList(fullTree.get());
            return localCategoryTree;
        }
        return loadCategoryTreeFromDb();
    }

    private List<MarketItemSearchDTO> resolveSearchSource(Long categoryL2Id) {
        if (categoryL2Id != null && localMarketIndex.isEmpty()) {
            return cacheService.get(CacheKeys.catalogMarketByL2(categoryL2Id), MARKET_SHARD_TYPE)
                    .orElseGet(() -> {
                        warmMarketCatalog();
                        if (!localMarketIndex.isEmpty()) {
                            return localMarketIndex.stream()
                                    .filter(i -> categoryL2Id.equals(i.getCategoryL2Id()))
                                    .collect(Collectors.toList());
                        }
                        return List.of();
                    });
        }
        return getAllMarketItems();
    }

    private List<MarketItemSearchDTO> loadMarketShardsFromRedis() {
        List<String> keys = cacheService.scanKeys(CacheKeys.CATALOG_MARKET_PATTERN);
        if (keys.isEmpty()) {
            return List.of();
        }
        keys.sort(String::compareTo);
        List<MarketItemSearchDTO> result = new ArrayList<>();
        for (String key : keys) {
            cacheService.get(key, MARKET_SHARD_TYPE).ifPresent(result::addAll);
        }
        return result;
    }

    private List<ItemCategoryVO> loadL2CategoryShardsFromRedis() {
        List<String> keys = cacheService.scanKeys(CacheKeys.CATALOG_CATEGORY_TREE_PATTERN);
        List<ItemCategoryVO> result = new ArrayList<>();
        for (String key : keys) {
            if (CacheKeys.CATALOG_CATEGORY_L1_ALL.equals(key)) {
                continue;
            }
            cacheService.get(key, ItemCategoryVO.class).ifPresent(result::add);
        }
        return result;
    }

    private List<ItemCategoryVO> mergeCategoryTree(List<ItemCategoryVO> l1List, List<ItemCategoryVO> l2List) {
        Map<Long, List<ItemCategoryVO>> childrenMap = l2List.stream()
                .filter(v -> v.getParentId() != null)
                .collect(Collectors.groupingBy(ItemCategoryVO::getParentId));
        List<ItemCategoryVO> roots = new ArrayList<>();
        for (ItemCategoryVO l1 : l1List) {
            ItemCategoryVO root = copyCategoryWithoutChildren(l1);
            List<ItemCategoryVO> children = new ArrayList<>(childrenMap.getOrDefault(root.getId(), List.of()));
            children.sort(Comparator
                    .comparing(ItemCategoryVO::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(ItemCategoryVO::getId));
            root.setChildren(children);
            roots.add(root);
        }
        return roots;
    }

    private void evictStaleKeys(String pattern, Set<String> keepKeys, Set<String> alwaysKeep) {
        for (String key : cacheService.scanKeys(pattern)) {
            if (alwaysKeep.contains(key) || keepKeys.contains(key)) {
                continue;
            }
            cacheService.delete(key);
        }
    }

    private boolean hasL2CategoriesInDb() {
        Long count = itemCategoryMapper.selectCount(
                new LambdaQueryWrapper<ItemCategory>().eq(ItemCategory::getLevel, 2));
        return count != null && count > 0;
    }

    private CatalogCacheMetaVO getOrCreateMeta() {
        return cacheService.get(CacheKeys.CATALOG_META, CatalogCacheMetaVO.class).orElse(new CatalogCacheMetaVO());
    }

    private List<ItemCategoryVO> loadCategoryTreeFromDb() {
        List<ItemCategory> all = itemCategoryMapper.selectList(
                new LambdaQueryWrapper<ItemCategory>().orderByAsc(ItemCategory::getSortOrder, ItemCategory::getId));
        List<ItemCategoryVO> vos = all.stream().map(this::toCategoryVo).collect(Collectors.toList());
        Map<Long, List<ItemCategoryVO>> childrenMap = vos.stream()
                .filter(v -> v.getParentId() != null)
                .collect(Collectors.groupingBy(ItemCategoryVO::getParentId));
        List<ItemCategoryVO> roots = vos.stream().filter(v -> v.getLevel() != null && v.getLevel() == 1).collect(Collectors.toList());
        attachChildren(roots, childrenMap);
        return roots;
    }

    /**
     * 把每一层的下级挂到 children，三级及更深分类也会留在树里。
     * @param nodes 当前层
     * @param childrenMap 上级 ID 到直接下级
     */
    private void attachChildren(List<ItemCategoryVO> nodes, Map<Long, List<ItemCategoryVO>> childrenMap) {
        for (ItemCategoryVO node : nodes) {
            List<ItemCategoryVO> children = childrenMap.getOrDefault(node.getId(), new ArrayList<>());
            node.setChildren(children);
            attachChildren(children, childrenMap);
        }
    }

    private int countCategories(List<ItemCategoryVO> nodes) {
        int count = 0;
        for (ItemCategoryVO node : nodes) {
            count++;
            if (node.getChildren() != null && !node.getChildren().isEmpty()) {
                count += countCategories(node.getChildren());
            }
        }
        return count;
    }

    private ItemCategoryVO copyCategoryWithoutChildren(ItemCategoryVO source) {
        ItemCategoryVO copy = new ItemCategoryVO();
        BeanUtil.copyProperties(source, copy);
        copy.setChildren(null);
        return copy;
    }

    private boolean contains(String text, String kw) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(kw);
    }

    private ItemCategoryVO toCategoryVo(ItemCategory c) {
        ItemCategoryVO vo = new ItemCategoryVO();
        BeanUtil.copyProperties(c, vo);
        return vo;
    }

    private MarketItemSearchDTO toSearchDto(MarketItem item) {
        MarketItemSearchDTO dto = new MarketItemSearchDTO();
        dto.setId(item.getId());
        dto.setGoodId(item.getGoodId());
        dto.setName(item.getName());
        dto.setMarketHashName(item.getMarketHashName());
        dto.setImageUrl(item.getImageUrl());
        dto.setCategoryL1Id(item.getCategoryL1Id());
        dto.setCategoryL2Id(item.getCategoryL2Id());
        dto.setWearLevel(item.getWearLevel());
        dto.setIsStattrak(item.getIsStattrak());
        return dto;
    }

    private MarketItemVO toVo(MarketItemSearchDTO dto) {
        MarketItemVO vo = new MarketItemVO();
        vo.setId(dto.getId());
        vo.setGoodId(dto.getGoodId());
        vo.setName(dto.getName());
        vo.setMarketHashName(dto.getMarketHashName());
        vo.setImageUrl(dto.getImageUrl());
        vo.setCategoryL1Id(dto.getCategoryL1Id());
        vo.setCategoryL2Id(dto.getCategoryL2Id());
        vo.setWearLevel(dto.getWearLevel());
        vo.setIsStattrak(dto.getIsStattrak());
        vo.setStatus(1);
        return vo;
    }
}
