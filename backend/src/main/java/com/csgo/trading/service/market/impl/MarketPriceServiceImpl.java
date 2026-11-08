package com.csgo.trading.service.market.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.mapper.item.MarketItemCategoryMapper;
import com.csgo.trading.mapper.trade.ItemMapper;
import com.csgo.trading.service.item.ItemCategoryService;
import com.csgo.trading.service.item.MarketItemImageService;
import com.csgo.trading.service.item.MarketItemService;
import com.csgo.trading.service.market.MarketPriceService;
import com.csgo.trading.service.monitor.MonitorPriceService;
import com.csgo.trading.util.CategoryIdParser;
import com.csgo.trading.vo.item.ItemCategoryLinkVO;
import com.csgo.trading.vo.monitor.MonitorPriceQuote;
import com.csgo.trading.vo.trade.InventoryGroupVO;
import com.csgo.trading.vo.trade.ItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * CSGO 饰品市价与库存分组展示实现。
 * <p>
 * 库存不再单独维护 {@code price:yyyp} 价格键。分组查询和手动刷新都走
 * {@link MonitorPriceService} 的共用缓存：按 goodId 读取，10 分钟内直接拼接，过期或未命中再回源。
 * 手动刷新会批量拉取当前库存饰品价格、写入共用缓存，并在响应里直接返回带市价的库存分组。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class MarketPriceServiceImpl implements MarketPriceService {

    private final ItemMapper itemMapper;
    private final MarketItemCategoryMapper marketItemCategoryMapper;
    private final ItemCategoryService itemCategoryService;
    private final MarketItemImageService marketItemImageService;
    private final MarketItemService marketItemService;
    private final MonitorPriceService monitorPriceService;
    private final StringRedisTemplate redisTemplate;

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int REFRESH_LIMIT_SECONDS = 5;
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    /**
     * 5 秒限流后，批量拉取当前库存饰品市价并写入与饰品监控共用的 10 分钟缓存。
     * 响应直接带上已拼好市价的库存分组，前端不必再单独请求列表。
     * @param userId 用户唯一标识
     * @return 含 refreshedCount、priceUpdatedAt 与 groups 的结果
     */
    @Override
    public Map<String, Object> refreshInventoryPrices(Long userId) {
        acquireRefreshPermit(userId);
        long startedAt = System.currentTimeMillis();
        try {
            List<ItemVO> items = itemMapper.getInventoryItems(userId);
            items.stream()
                    .filter(i -> i.getGoodId() != null)
                    .filter(i -> i.getImageUrl() == null || i.getImageUrl().isBlank())
                    .map(ItemVO::getGoodId)
                    .distinct()
                    .limit(5)
                    .forEach(marketItemImageService::ensureImageUrlByGoodId);
            Map<Integer, String> hashes = resolveInventoryHashes(items);
            Map<Integer, MonitorPriceQuote> quotes = monitorPriceService.refreshQuotes(hashes);
            applyQuotes(items, quotes);
            attachCategoryLinks(items);
            LocalDateTime last = LocalDateTime.now(SHANGHAI);
            redisTemplate.opsForValue().set(lastRefreshKey(userId), last.format(FMT),
                    CacheKeys.MONITOR_PRICE_TTL_MINUTES, TimeUnit.MINUTES);
            Map<String, Object> result = new HashMap<>();
            result.put("refreshedCount", quotes.size());
            result.put("priceUpdatedAt", last.format(FMT));
            result.put("groups", buildGroups(items));
            return result;
        } finally {
            releaseRefreshPermit(userId, startedAt);
        }
    }

    /**
     * 同一用户刷新进行中或 5 秒冷却期内拒绝再次触发。
     * @param userId 用户唯一标识
     */
    private void acquireRefreshPermit(Long userId) {
        Boolean ok = redisTemplate.opsForValue().setIfAbsent(
                refreshLimitKey(userId), "running", 60, TimeUnit.SECONDS);
        if (Boolean.TRUE.equals(ok)) {
            return;
        }
        String current = redisTemplate.opsForValue().get(refreshLimitKey(userId));
        if ("running".equals(current)) {
            throw new RuntimeException("市价正在刷新，请稍后再试");
        }
        throw new RuntimeException("请 5 秒后再试");
    }

    /**
     * 执行不足 5 秒时保留剩余冷却；超过 5 秒则立刻允许下一次刷新。
     * @param userId 用户唯一标识
     * @param startedAt 本次刷新开始的毫秒时间
     */
    private void releaseRefreshPermit(Long userId, long startedAt) {
        long remain = REFRESH_LIMIT_SECONDS * 1000L - (System.currentTimeMillis() - startedAt);
        if (remain > 0) {
            redisTemplate.opsForValue().set(refreshLimitKey(userId), "cooldown", remain, TimeUnit.MILLISECONDS);
        } else {
            redisTemplate.delete(refreshLimitKey(userId));
        }
    }

    /**
     * 从 Redis price:refresh:{userId} 读取上次手动刷新时间。列表上的价格时间以共用缓存为准。
     * @param userId 用户唯一标识
     * @return 上次手动刷新时间；从未刷新或已过期时返回 null
     */
    @Override
    public LocalDateTime getLastRefreshTime(Long userId) {
        String val = redisTemplate.opsForValue().get(lastRefreshKey(userId));
        if (val == null) {
            return null;
        }
        return LocalDateTime.parse(val, FMT);
    }

    /**
     * 筛选、按 goodId/名称+磨损分组展示库存，从共用市价缓存拼接 currentPrice 与 unrealizedPnl。
     * 选中分类会连同下级一起命中。uncategorized 为 true 时再并上没有任何关联的饰品。
     * @param userId 用户唯一标识
     * @param itemName 饰品中文名包含匹配，为空则不过滤
     * @param categoryIds 逗号分隔的分类 ID
     * @param uncategorized 是否包含未分类饰品
     * @return 库存分组视图
     */
    @Override
    public List<InventoryGroupVO> getGroupedInventory(Long userId, String itemName, String categoryIds, Boolean uncategorized) {
        List<ItemVO> items = itemMapper.getInventoryItems(userId);
        attachCategoryLinks(items);
        items = filterInventoryItems(items, itemName, itemCategoryService.expandWithDescendants(CategoryIdParser.parse(categoryIds)), Boolean.TRUE.equals(uncategorized));
        Map<Integer, MonitorPriceQuote> quotes = monitorPriceService.loadQuotes(resolveInventoryHashes(items));
        applyQuotes(items, quotes);
        return buildGroups(items);
    }

    /**
     * 按名称与多分类过滤库存明细。分类 ID 需要已经展开过下级。
     * @param items 已回填分类关联的库存
     * @param itemName 名称关键字
     * @param expandedCategoryIds 自身及下级分类
     * @param uncategorized 是否保留没有任何关联的饰品
     * @return 过滤后的库存
     */
    private List<ItemVO> filterInventoryItems(List<ItemVO> items, String itemName, List<Long> expandedCategoryIds, boolean uncategorized) {
        if (StrUtil.isNotBlank(itemName)) {
            items = items.stream()
                    .filter(i -> i.getItemName() != null && i.getItemName().contains(itemName))
                    .collect(Collectors.toList());
        }
        boolean filterCategory = CollUtil.isNotEmpty(expandedCategoryIds) || uncategorized;
        if (!filterCategory) {
            return items;
        }
        Set<Long> expanded = CollUtil.isEmpty(expandedCategoryIds) ? Set.of() : Set.copyOf(expandedCategoryIds);
        return items.stream().filter(item -> {
            List<Long> ids = item.getCategoryIds();
            boolean empty = CollUtil.isEmpty(ids);
            boolean hit = !empty && ids.stream().anyMatch(expanded::contains);
            if (CollUtil.isNotEmpty(expanded) && uncategorized) {
                return hit || empty;
            }
            if (uncategorized) {
                return empty;
            }
            return hit;
        }).collect(Collectors.toList());
    }

    /**
     * 按 goodId 回填全部分类。没有 goodId 的旧库存退回库存上的一二级字段。
     * @param items 库存明细
     */
    private void attachCategoryLinks(List<ItemVO> items) {
        if (CollUtil.isEmpty(items)) {
            return;
        }
        List<Integer> goodIds = items.stream().map(ItemVO::getGoodId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        Map<Integer, List<ItemCategoryLinkVO>> grouped = new HashMap<>();
        if (CollUtil.isNotEmpty(goodIds)) {
            for (ItemCategoryLinkVO link : marketItemCategoryMapper.selectLinksByGoodIds(goodIds)) {
                grouped.computeIfAbsent(link.getGoodId(), key -> new ArrayList<>()).add(link);
            }
        }
        for (ItemVO item : items) {
            List<ItemCategoryLinkVO> links = item.getGoodId() == null ? List.of() : grouped.getOrDefault(item.getGoodId(), List.of());
            if (CollUtil.isEmpty(links) && item.getGoodId() == null) {
                List<Long> ids = new ArrayList<>();
                if (item.getCategoryL2Id() != null) {
                    ids.add(item.getCategoryL2Id());
                }
                if (item.getCategoryL1Id() != null && !ids.contains(item.getCategoryL1Id())) {
                    ids.add(item.getCategoryL1Id());
                }
                item.setCategoryIds(ids);
                item.setCategoryNames(item.getCategoryL2Name());
                continue;
            }
            List<Long> ids = links.stream().map(ItemCategoryLinkVO::getCategoryId).distinct().collect(Collectors.toList());
            String names = links.stream().map(ItemCategoryLinkVO::getCategoryName).filter(StrUtil::isNotBlank).distinct().collect(Collectors.joining("、"));
            item.setCategoryIds(ids);
            item.setCategoryNames(StrUtil.isBlank(names) ? null : names);
        }
    }

    /**
     * 把共用市价缓存拼到每件库存的 currentPrice、浮盈和价格时间。
     * @param items 当前用户未售出库存
     * @param quotes 按 goodId 取到的有效市价
     */
    private void applyQuotes(List<ItemVO> items, Map<Integer, MonitorPriceQuote> quotes) {
        if (CollUtil.isEmpty(items) || CollUtil.isEmpty(quotes)) {
            return;
        }
        for (ItemVO item : items) {
            if (item.getGoodId() == null) {
                continue;
            }
            MonitorPriceQuote quote = quotes.get(item.getGoodId());
            if (quote == null || quote.getPrice() == null) {
                continue;
            }
            item.setCurrentPrice(quote.getPrice());
            item.setPriceUpdatedAt(quote.getUpdatedAt());
            if (item.getPurchasePrice() != null) {
                item.setUnrealizedPnl(quote.getPrice().subtract(item.getPurchasePrice()));
            }
        }
    }

    /**
     * 按 goodId 或名称+磨损把库存明细聚合成前端分组视图。
     * @param items 已拼好市价的库存明细
     * @return 分组列表
     */
    private List<InventoryGroupVO> buildGroups(List<ItemVO> items) {
        Map<String, List<ItemVO>> grouped = items.stream().collect(Collectors.groupingBy(i -> {
            String wear = i.getWearLevel() != null ? i.getWearLevel() : "";
            if (i.getGoodId() != null) {
                return "g:" + i.getGoodId() + ":" + wear;
            }
            return "n:" + i.getItemName() + ":" + wear;
        }, LinkedHashMap::new, Collectors.toList()));
        List<InventoryGroupVO> groups = new ArrayList<>();
        for (List<ItemVO> groupItems : grouped.values()) {
            InventoryGroupVO group = new InventoryGroupVO();
            ItemVO first = groupItems.get(0);
            group.setGoodId(first.getGoodId());
            group.setItemName(first.getItemName());
            group.setMarketHashName(first.getMarketHashName());
            group.setImageUrl(first.getImageUrl());
            group.setCategoryL1Id(first.getCategoryL1Id());
            group.setCategoryL2Id(first.getCategoryL2Id());
            group.setCategoryL2Name(first.getCategoryNames() != null ? first.getCategoryNames() : first.getCategoryL2Name());
            group.setCategoryIds(first.getCategoryIds() == null ? List.of() : first.getCategoryIds());
            group.setCategoryNames(first.getCategoryNames());
            group.setWearLevel(first.getWearLevel());
            group.setCount(groupItems.size());
            group.setCurrentPrice(first.getCurrentPrice());
            group.setPriceUpdatedAt(first.getPriceUpdatedAt());
            BigDecimal totalPurchase = groupItems.stream()
                    .map(ItemVO::getPurchasePrice)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            group.setTotalPurchasePrice(totalPurchase);
            if (!groupItems.isEmpty()) {
                group.setAvgPurchasePrice(totalPurchase.divide(
                        BigDecimal.valueOf(groupItems.size()), 2, RoundingMode.HALF_UP));
            }
            if (first.getCurrentPrice() != null) {
                BigDecimal totalCurrent = first.getCurrentPrice()
                        .multiply(BigDecimal.valueOf(groupItems.size()));
                group.setTotalUnrealizedPnl(totalCurrent.subtract(totalPurchase));
            }
            group.setItems(groupItems);
            groups.add(group);
        }
        return groups;
    }

    /**
     * 抽出库存里可询价的 goodId 与英文名。库存表没有英文名时，从饰品目录按 goodId 补全。
     * @param items 库存明细
     * @return key 为 goodId，value 为 marketHashName
     */
    private Map<Integer, String> resolveInventoryHashes(List<ItemVO> items) {
        Map<Integer, String> hashByGoodId = new LinkedHashMap<>();
        if (CollUtil.isEmpty(items)) {
            return hashByGoodId;
        }
        for (ItemVO item : items) {
            if (item.getGoodId() == null) {
                continue;
            }
            String hash = item.getMarketHashName();
            if (StrUtil.isBlank(hash)) {
                MarketItem marketItem = marketItemService.getByGoodId(item.getGoodId());
                if (marketItem != null && StrUtil.isNotBlank(marketItem.getMarketHashName())) {
                    hash = marketItem.getMarketHashName();
                    item.setMarketHashName(hash);
                }
            }
            if (StrUtil.isNotBlank(hash)) {
                hashByGoodId.putIfAbsent(item.getGoodId(), hash);
            }
        }
        return hashByGoodId;
    }

    /**
     * 手动刷新冷却键。进行中为 running，结束后短暂为 cooldown。
     * @param userId 用户唯一标识
     * @return Redis 键
     */
    private String refreshLimitKey(Long userId) {
        return "price:refresh:limit:" + userId;
    }

    /**
     * 上次手动刷新时间键，只给刷新按钮的提示用，列表价格不读这个键。
     * @param userId 用户唯一标识
     * @return Redis 键
     */
    private String lastRefreshKey(Long userId) {
        return "price:refresh:" + userId;
    }
}
