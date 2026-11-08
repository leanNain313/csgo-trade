package com.csgo.trading.service.item.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.client.csqaq.CsqaqApiQueueProducer;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.config.properties.CacheProperties;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.mapper.item.MarketItemMapper;
import com.csgo.trading.service.item.CatalogCacheService;
import com.csgo.trading.service.item.ItemCatalogImportService;
import com.csgo.trading.service.item.ItemCategoryService;
import com.csgo.trading.service.item.MarketItemImageService;
import com.csgo.trading.service.item.MarketItemService;
import com.csgo.trading.util.CategoryIdParser;
import com.csgo.trading.vo.item.MarketItemVO;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * CSGO 饰品市场目录管理实现，涵盖联想搜索、分页维护、分类/状态变更与目录导入。
 * Redis：marketGood(goodId) 单条缓存、suggest 短期缓存；变更后 evict 并 warm CatalogCacheService。
 */
@Service
@RequiredArgsConstructor
public class MarketItemServiceImpl implements MarketItemService {

    private final MarketItemMapper marketItemMapper;
    private final ItemCatalogImportService catalogImportService;
    private final CsqaqApiQueueProducer csqaqApiQueueProducer;
    private final RedisCacheService cacheService;
    private final CacheProperties cacheProperties;
    private final CatalogCacheService catalogCacheService;
    private final MarketItemImageService marketItemImageService;
    private final ItemCategoryService itemCategoryService;

    /**
     * 联想搜索。带分类时直接查关联表；不带分类时优先目录缓存，没有再查库并写入短期缓存。
     * @param keyword 关键词
     * @param categoryIds 逗号分隔的分类 ID，为空则不限分类
     * @param limit 条数上限（最大 50）
     * @return 饰品目录视图列表
     */
    @Override
    public List<MarketItemVO> suggest(String keyword, String categoryIds, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        List<Long> expanded = itemCategoryService.expandWithDescendants(CategoryIdParser.parse(categoryIds));
        if (CollUtil.isNotEmpty(expanded)) {
            return marketItemMapper.suggest(keyword, expanded, safeLimit);
        }
        if (keyword != null && !keyword.isBlank()) {
            List<MarketItemVO> fromCatalog = catalogCacheService.search(keyword, null, safeLimit);
            if (!fromCatalog.isEmpty()) {
                return fromCatalog;
            }
        }
        String cacheKey = CacheKeys.marketSuggest(null, keyword, safeLimit);
        return cacheService.get(cacheKey, new TypeReference<List<MarketItemVO>>() {})
                .orElseGet(() -> {
                    List<MarketItemVO> list = marketItemMapper.suggest(keyword, null, safeLimit);
                    cacheService.set(cacheKey, list,
                            cacheProperties.getSuggestTtlMinutes(), TimeUnit.MINUTES);
                    return list;
                });
    }

    /**
     * 管理后台分页查询目录，结果 enrichImages 补全图片。
     * @param current 页码
     * @param size 每页条数
     * @param keyword 关键词
     * @param categoryIds 逗号分隔的分类 ID
     * @param status 启用状态
     * @return 分页结果
     */
    @Override
    public PageResult<MarketItemVO> page(Long current, Long size, String keyword, String categoryIds, Integer status) {
        Page<MarketItemVO> page = new Page<>(current, size);
        List<Long> expanded = itemCategoryService.expandWithDescendants(CategoryIdParser.parse(categoryIds));
        marketItemMapper.selectPageVO(page, keyword, CollUtil.isEmpty(expanded) ? null : expanded, status);
        marketItemImageService.enrichImages(page.getRecords());
        return PageResult.of(page.getRecords(), page.getTotal(), current, size);
    }

    /**
     * 按 goodId 获取目录实体，读 Redis 单条缓存；ensureImageUrl 后回写缓存。
     * @param goodId 悠悠有品 goodId
     * @return 目录实体；goodId 为 null 或不存在返回 null
     */
    @Override
    public MarketItem getByGoodId(Integer goodId) {
        if (goodId == null) {
            return null;
        }
        MarketItem item = cacheService.get(CacheKeys.marketGood(goodId), MarketItem.class)
                .orElseGet(() -> {
                    MarketItem found = marketItemMapper.selectOne(
                            new LambdaQueryWrapper<MarketItem>().eq(MarketItem::getGoodId, goodId));
                    if (found != null) {
                        cacheService.set(CacheKeys.marketGood(goodId), found,
                                cacheProperties.getMarketItemTtlHours(), TimeUnit.HOURS);
                    }
                    return found;
                });
        if (item != null) {
            marketItemImageService.ensureImageUrl(item);
            cacheService.set(CacheKeys.marketGood(goodId), item,
                    cacheProperties.getMarketItemTtlHours(), TimeUnit.HOURS);
        }
        return item;
    }

    /**
     * 更新目录分类，evict marketGood 并 warmMarketCatalog。
     * @param id 目录表主键
     * @param categoryL1Id 一级分类
     * @param categoryL2Id 二级分类
     * @throws RuntimeException 饰品不存在
     */
    @Override
    public void updateCategory(Long id, Long categoryL1Id, Long categoryL2Id) {
        MarketItem item = marketItemMapper.selectById(id);
        if (item == null) throw new RuntimeException("饰品不存在");
        item.setCategoryL1Id(categoryL1Id);
        item.setCategoryL2Id(categoryL2Id);
        marketItemMapper.updateById(item);
        itemCategoryService.ensureLinks(item.getId(), java.util.List.of(categoryL1Id, categoryL2Id));
        cacheService.evictMarketGood(item.getGoodId());
        catalogCacheService.warmMarketCatalog();
    }

    /**
     * 更新目录启用状态，evict marketGood 并 warmMarketCatalog。
     * @param id 目录表主键
     * @param status 1 启用 0 停用
     * @throws RuntimeException 饰品不存在
     */
    @Override
    public void updateStatus(Long id, Integer status) {
        MarketItem item = marketItemMapper.selectById(id);
        if (item == null) throw new RuntimeException("饰品不存在");
        item.setStatus(status);
        marketItemMapper.updateById(item);
        cacheService.evictMarketGood(item.getGoodId());
        catalogCacheService.warmMarketCatalog();
    }

    /**
     * 从文件导入目录，evict 分类与市场缓存后 warmAll。
     * @param filePath JSON 文件路径
     * @return 导入统计
     */
    @Override
    public Map<String, Object> importFromFile(String filePath) {
        Map<String, Object> result = catalogImportService.importFromFile(filePath);
        cacheService.evictCategoryCache();
        cacheService.evictMarketCache();
        catalogCacheService.warmAll();
        return result;
    }

    /**
     * 将 CSQAQ 全量 goodsId 同步任务入队（异步），立即返回 queued 状态。
     * @return 入队结果 Map
     */
    @Override
    public Map<String, Object> syncFromApi() {
        csqaqApiQueueProducer.enqueue(CsqaqApiStrategyEnum.ALL_GOODS_ID, Map.of());
        Map<String, Object> result = new HashMap<>();
        result.put("queued", true);
        result.put("message", "全量 goodsId 同步已入队，后台按 1 次/秒限速执行");
        return result;
    }
}
