package com.csgo.trading.service.item.impl;

import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.dto.item.MarketItemSearchDTO;
import com.csgo.trading.entity.item.ItemCategory;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.mapper.item.ItemCategoryMapper;
import com.csgo.trading.mapper.item.MarketItemMapper;
import com.csgo.trading.vo.item.ItemCategoryVO;
import com.csgo.trading.vo.item.MarketItemVO;
import com.fasterxml.jackson.core.type.TypeReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogCacheServiceImplTest {

    @Mock
    private ItemCategoryMapper itemCategoryMapper;
    @Mock
    private MarketItemMapper marketItemMapper;
    @Mock
    private RedisCacheService cacheService;

    @InjectMocks
    private CatalogCacheServiceImpl catalogCacheService;

    @BeforeEach
    void setUp() {
        lenient().when(cacheService.scanKeys(anyString())).thenReturn(List.of());
        when(cacheService.get(eq(CacheKeys.CATALOG_META), eq(com.csgo.trading.vo.item.CatalogCacheMetaVO.class)))
                .thenReturn(Optional.empty());
        catalogCacheService.clearAll();
    }

    @Test
    void warmMarketCatalog_writesShardsByCategoryL2() {
        MarketItem item1 = marketItem(1L, 101L, "AK-47 | Redline");
        MarketItem item2 = marketItem(2L, 205L, "AWP | Dragon Lore");
        MarketItem item3 = marketItem(3L, 205L, "AWP | Asiimov");
        when(marketItemMapper.selectList(any())).thenReturn(List.of(item1, item2, item3));
        when(cacheService.scanKeys(CacheKeys.CATALOG_MARKET_PATTERN)).thenReturn(List.of());

        catalogCacheService.warmMarketCatalog();

        verify(cacheService).setPersistent(eq(CacheKeys.catalogMarketByL2(101L)), anyList());
        verify(cacheService).setPersistent(eq(CacheKeys.catalogMarketByL2(205L)), anyList());
        verify(cacheService).delete(CacheKeys.CATALOG_MARKET_ALL);
        assertEquals(3, catalogCacheService.getAllMarketItems().size());
    }

    @Test
    void warmCategories_writesL1AndL2Shards() {
        ItemCategory l1 = category(1L, null, 1, "步枪");
        ItemCategory l2a = category(101L, 1L, 2, "AK-47");
        ItemCategory l2b = category(205L, 1L, 2, "AWP");
        when(itemCategoryMapper.selectList(any())).thenReturn(List.of(l1, l2a, l2b));
        when(cacheService.scanKeys(CacheKeys.CATALOG_CATEGORY_TREE_PATTERN)).thenReturn(List.of());

        catalogCacheService.warmCategories();

        verify(cacheService).setPersistent(eq(CacheKeys.CATALOG_CATEGORY_L1_ALL), anyList());
        verify(cacheService).setPersistent(eq(CacheKeys.catalogCategoryL2(101L)), any(ItemCategoryVO.class));
        verify(cacheService).setPersistent(eq(CacheKeys.catalogCategoryL2(205L)), any(ItemCategoryVO.class));
        verify(cacheService).delete(CacheKeys.CATALOG_CATEGORY_TREE);
    }

    @Test
    void getCategoryTree_prefersFullTreeKeyOverShards() {
        ItemCategoryVO l1 = categoryVo(1L, null, 1, "步枪");
        ItemCategoryVO l2 = categoryVo(101L, 1L, 2, "AK-47");
        l1.setChildren(List.of(l2));

        when(cacheService.get(eq(CacheKeys.CATEGORY_TREE), any(TypeReference.class)))
                .thenReturn(Optional.of(List.of(l1)));

        List<ItemCategoryVO> tree = catalogCacheService.getCategoryTree();

        assertEquals(1, tree.size());
        assertEquals(1, tree.get(0).getChildren().size());
        verify(cacheService, never()).scanKeys(anyString());
        verify(cacheService, never()).get(eq(CacheKeys.CATALOG_CATEGORY_L1_ALL), any(TypeReference.class));
    }

    @Test
    void getCategoryTree_mergesL1AndL2Shards() {
        ItemCategoryVO l1 = categoryVo(1L, null, 1, "步枪");
        ItemCategoryVO l2a = categoryVo(101L, 1L, 2, "AK-47");
        ItemCategoryVO l2b = categoryVo(205L, 1L, 2, "AWP");

        when(cacheService.get(eq(CacheKeys.CATEGORY_TREE), any(TypeReference.class)))
                .thenReturn(Optional.empty());
        when(cacheService.get(eq(CacheKeys.CATALOG_CATEGORY_L1_ALL), any(TypeReference.class)))
                .thenReturn(Optional.of(List.of(l1)));
        when(cacheService.scanKeys(CacheKeys.CATALOG_CATEGORY_TREE_PATTERN))
                .thenReturn(List.of(
                        CacheKeys.CATALOG_CATEGORY_L1_ALL,
                        CacheKeys.catalogCategoryL2(101L),
                        CacheKeys.catalogCategoryL2(205L)));
        when(cacheService.get(eq(CacheKeys.catalogCategoryL2(101L)), eq(ItemCategoryVO.class)))
                .thenReturn(Optional.of(l2a));
        when(cacheService.get(eq(CacheKeys.catalogCategoryL2(205L)), eq(ItemCategoryVO.class)))
                .thenReturn(Optional.of(l2b));

        List<ItemCategoryVO> tree = catalogCacheService.getCategoryTree();

        assertEquals(1, tree.size());
        assertEquals("步枪", tree.get(0).getCategoryName());
        assertEquals(2, tree.get(0).getChildren().size());
        assertEquals("AK-47", tree.get(0).getChildren().get(0).getCategoryName());
        verify(cacheService).setPersistent(eq(CacheKeys.CATEGORY_TREE), anyList());
    }

    @Test
    void search_withCategoryL2_readsSingleShardWhenLocalIndexEmpty() {
        MarketItemSearchDTO ak = searchDto(1L, 101L, "AK-47 | Redline", "ak-47 redline");
        MarketItemSearchDTO awp = searchDto(2L, 205L, "AWP | Dragon Lore", "awp dragon lore");

        when(cacheService.get(eq(CacheKeys.catalogMarketByL2(101L)), any(TypeReference.class)))
                .thenReturn(Optional.of(List.of(ak)));
        when(cacheService.scanKeys(CacheKeys.CATALOG_MARKET_PATTERN)).thenReturn(List.of());

        List<MarketItemVO> result = catalogCacheService.search("ak", 101L, 10);

        assertEquals(1, result.size());
        assertEquals("AK-47 | Redline", result.get(0).getName());
        verify(cacheService, never()).get(eq(CacheKeys.catalogMarketByL2(205L)), any(TypeReference.class));
    }

    @Test
    void catalogMarketByL2_keyFormatUsesModulo10() {
        assertEquals("cache:catalog:market:205:5", CacheKeys.catalogMarketByL2(205L));
        assertEquals("cache:catalog:market:0:0", CacheKeys.catalogMarketByL2(null));
    }

    @Test
    void catalogCategoryL2_keyFormatUsesModulo10() {
        assertEquals("cache:catalog:category:tree:101:1", CacheKeys.catalogCategoryL2(101L));
    }

    private MarketItem marketItem(Long id, Long categoryL2Id, String name) {
        MarketItem item = new MarketItem();
        item.setId(id);
        item.setGoodId(id.intValue());
        item.setName(name);
        item.setMarketHashName(name.toLowerCase());
        item.setCategoryL2Id(categoryL2Id);
        item.setCategoryL1Id(1L);
        item.setStatus(1);
        return item;
    }

    private MarketItemSearchDTO searchDto(Long id, Long categoryL2Id, String name, String hashName) {
        MarketItemSearchDTO dto = new MarketItemSearchDTO();
        dto.setId(id);
        dto.setGoodId(id.intValue());
        dto.setName(name);
        dto.setMarketHashName(hashName);
        dto.setCategoryL2Id(categoryL2Id);
        dto.setCategoryL1Id(1L);
        return dto;
    }

    private ItemCategory category(Long id, Long parentId, int level, String name) {
        ItemCategory cat = new ItemCategory();
        cat.setId(id);
        cat.setParentId(parentId);
        cat.setLevel(level);
        cat.setCategoryName(name);
        cat.setSortOrder(0);
        return cat;
    }

    private ItemCategoryVO categoryVo(Long id, Long parentId, int level, String name) {
        ItemCategoryVO vo = new ItemCategoryVO();
        vo.setId(id);
        vo.setParentId(parentId);
        vo.setLevel(level);
        vo.setCategoryName(name);
        vo.setSortOrder(0);
        return vo;
    }
}
