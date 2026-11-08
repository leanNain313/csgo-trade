package com.csgo.trading.service.item.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.constant.ItemCategoryConstants;
import com.csgo.trading.dto.item.ClassifyResult;
import com.csgo.trading.entity.item.ItemCategory;
import com.csgo.trading.entity.item.ItemType;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.mapper.item.ItemCategoryMapper;
import com.csgo.trading.mapper.item.ItemTypeMapper;
import com.csgo.trading.mapper.item.MarketItemMapper;
import com.csgo.trading.service.item.CatalogCacheService;
import com.csgo.trading.service.item.ItemCatalogImportService;
import com.csgo.trading.service.item.ItemCategoryService;
import com.csgo.trading.util.ItemNameClassifier;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * CSGO 饰品目录 JSON 批量导入实现，解析 CSQAQ 数据自动分类并 upsert market_item。
 * 导入完成后 evict 分类与市场 Redis 缓存并 catalogCacheService.warmAll；进程内 level1/level2 ID 缓存加速分类创建。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ItemCatalogImportServiceImpl implements ItemCatalogImportService {

    private final MarketItemMapper marketItemMapper;
    private final ItemCategoryMapper itemCategoryMapper;
    private final ItemTypeMapper itemTypeMapper;
    private final ObjectMapper objectMapper;
    private final RedisCacheService cacheService;
    private final CatalogCacheService catalogCacheService;
    private final ItemCategoryService itemCategoryService;

    private final Map<String, Long> level1IdCache = new HashMap<>();
    private final Map<String, Long> level2IdCache = new HashMap<>();

    /**
     * 从 JSON 文件解析饰品列表，按名称自动分类，批量 insert/update market_item，迁移遗留类型并刷新缓存。
     * @param filePath JSON 文件路径
     * @return total、inserted、updated、durationMs
     * @throws RuntimeException 文件不存在或解析失败
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> importFromFile(String filePath) {
        long start = System.currentTimeMillis();
        try {
            Path path = Path.of(filePath);
            if (!Files.exists(path)) {
                throw new RuntimeException("导入文件不存在: " + filePath);
            }
            String content = Files.readString(path);
            List<JsonNode> items = parseJsonItems(content);

            initLevel1Categories();
            level2IdCache.clear();

            int inserted = 0;
            int updated = 0;
            int batchSize = 500;
            List<MarketItem> batch = new ArrayList<>();

            for (JsonNode node : items) {
                int goodId = node.get("id").asInt();
                String name = node.get("name").asText();
                String hashName = node.has("market_hash_name") ? node.get("market_hash_name").asText() : "";

                ClassifyResult classified = ItemNameClassifier.classify(name);
                Long l1Id = getOrCreateLevel1(classified.getLevel1Name());
                Long l2Id = getOrCreateLevel2(l1Id, classified.getLevel2Name());

                MarketItem existing = marketItemMapper.selectOne(
                        new LambdaQueryWrapper<MarketItem>().eq(MarketItem::getGoodId, goodId));

                if (existing != null) {
                    existing.setName(name);
                    existing.setMarketHashName(hashName);
                    existing.setCategoryL1Id(l1Id);
                    existing.setCategoryL2Id(l2Id);
                    existing.setWearLevel(classified.getWearLevel());
                    itemCategoryService.ensureLinks(existing.getId(), List.of(l1Id, l2Id));
                    existing.setIsStattrak(classified.isStatTrak() ? 1 : 0);
                    existing.setIsSouvenir(classified.isSouvenir() ? 1 : 0);
                    marketItemMapper.updateById(existing);
                    updated++;
                } else {
                    MarketItem item = new MarketItem();
                    item.setGoodId(goodId);
                    item.setName(name);
                    item.setMarketHashName(hashName);
                    item.setCategoryL1Id(l1Id);
                    item.setCategoryL2Id(l2Id);
                    item.setWearLevel(classified.getWearLevel());
                    item.setIsStattrak(classified.isStatTrak() ? 1 : 0);
                    item.setIsSouvenir(classified.isSouvenir() ? 1 : 0);
                    item.setStatus(1);
                    batch.add(item);
                    if (batch.size() >= batchSize) {
                        flushBatch(batch);
                        inserted += batch.size();
                        batch.clear();
                    }
                }
            }
            if (!batch.isEmpty()) {
                int batchCount = batch.size();
                flushBatch(batch);
                inserted += batchCount;
            }

            migrateLegacyItemTypes();
            cacheService.evictCategoryCache();
            cacheService.evictMarketCache();
            catalogCacheService.warmAll();

            Map<String, Object> result = new HashMap<>();
            result.put("total", items.size());
            result.put("inserted", inserted);
            result.put("updated", updated);
            result.put("durationMs", System.currentTimeMillis() - start);
            log.info("饰品目录导入完成: {}", result);
            return result;
        } catch (Exception e) {
            throw new RuntimeException("导入失败: " + e.getMessage(), e);
        }
    }

    /**
     * 批量插入目录并补上一二级分类关联，不删除后来手工加的其它分类。
     * @param batch 待插入的目录饰品，插入后会带上主键
     */
    private void flushBatch(List<MarketItem> batch) {
        for (MarketItem item : batch) {
            marketItemMapper.insert(item);
            itemCategoryService.ensureLinks(item.getId(), List.of(item.getCategoryL1Id(), item.getCategoryL2Id()));
        }
    }

    /**
     * 解析 JSON 内容为 JsonNode 列表，支持数组根节点或对象键值对格式。
     * @param content 文件文本内容
     * @return 饰品 JSON 节点列表
     * @throws Exception JSON 解析异常
     */
    private List<JsonNode> parseJsonItems(String content) throws Exception {
        content = content.trim();
        if (content.startsWith("[")) {
            return objectMapper.readValue(content, new TypeReference<List<JsonNode>>() {});
        }
        List<JsonNode> list = new ArrayList<>();
        JsonNode root = objectMapper.readTree(content);
        if (root.isArray()) {
            root.forEach(list::add);
        } else if (root.isObject()) {
            root.fields().forEachRemaining(e -> list.add(e.getValue()));
        }
        return list;
    }

    /**
     * 初始化一级分类：加载已有记录并补全步枪、手枪、刀具等默认一级分类。
     */
    private void initLevel1Categories() {
        level1IdCache.clear();
        List<ItemCategory> existing = itemCategoryMapper.selectList(
                new LambdaQueryWrapper<ItemCategory>().eq(ItemCategory::getLevel, 1));
        for (ItemCategory c : existing) {
            level1IdCache.put(c.getCategoryName(), c.getId());
        }
        String[] defaults = {ItemCategoryConstants.RIFLE, ItemCategoryConstants.PISTOL, ItemCategoryConstants.SMG,
                ItemCategoryConstants.SNIPER, ItemCategoryConstants.SHOTGUN, ItemCategoryConstants.MACHINE_GUN,
                ItemCategoryConstants.KNIFE, ItemCategoryConstants.GLOVE, ItemCategoryConstants.STICKER,
                ItemCategoryConstants.CASE, ItemCategoryConstants.AGENT, ItemCategoryConstants.OTHER};
        int sort = 1;
        for (String name : defaults) {
            if (!level1IdCache.containsKey(name)) {
                ItemCategory cat = new ItemCategory();
                cat.setLevel(1);
                cat.setCategoryName(name);
                cat.setSortOrder(sort++);
                itemCategoryMapper.insert(cat);
                level1IdCache.put(name, cat.getId());
            }
        }
    }

    /**
     * 按一级分类名称获取或创建一级分类 ID，空名称归为 OTHER。
     * @param name 一级分类中文名
     * @return 一级分类 ID
     */
    private Long getOrCreateLevel1(String name) {
        if (name == null || name.isBlank()) name = ItemCategoryConstants.OTHER;
        return level1IdCache.computeIfAbsent(name, n -> {
            ItemCategory cat = new ItemCategory();
            cat.setLevel(1);
            cat.setCategoryName(n);
            cat.setSortOrder(50);
            itemCategoryMapper.insert(cat);
            return cat.getId();
        });
    }

    /**
     * 在指定一级分类下获取或创建二级分类 ID。
     * @param l1Id 一级分类 ID
     * @param name 二级分类名称（如具体枪型）
     * @return 二级分类 ID
     */
    private Long getOrCreateLevel2(Long l1Id, String name) {
        final String categoryName = (name == null || name.isBlank()) ? ItemCategoryConstants.OTHER : name;
        String key = l1Id + ":" + categoryName;
        return level2IdCache.computeIfAbsent(key, k -> {
            ItemCategory existing = itemCategoryMapper.selectOne(new LambdaQueryWrapper<ItemCategory>()
                    .eq(ItemCategory::getParentId, l1Id)
                    .eq(ItemCategory::getCategoryName, categoryName)
                    .eq(ItemCategory::getLevel, 2));
            if (existing != null) return existing.getId();
            ItemCategory cat = new ItemCategory();
            cat.setParentId(l1Id);
            cat.setLevel(2);
            cat.setCategoryName(categoryName);
            cat.setSortOrder(0);
            itemCategoryMapper.insert(cat);
            return cat.getId();
        });
    }

    /**
     * 将 item_type 表中未绑定的类型按名称分类并写入对应二级分类的 legacyItemTypeId。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void migrateLegacyItemTypes() {
        List<ItemType> types = itemTypeMapper.selectList(null);
        for (ItemType type : types) {
            ItemCategory bound = itemCategoryMapper.selectOne(new LambdaQueryWrapper<ItemCategory>()
                    .eq(ItemCategory::getLegacyItemTypeId, type.getId()));
            if (bound != null) continue;

            ClassifyResult classified = ItemNameClassifier.classify(type.getTypeName());
            Long l1Id = getOrCreateLevel1(classified.getLevel1Name());
            Long l2Id = getOrCreateLevel2(l1Id, type.getTypeName());

            ItemCategory l2 = itemCategoryMapper.selectById(l2Id);
            if (l2 != null && l2.getLegacyItemTypeId() == null) {
                l2.setLegacyItemTypeId(type.getId());
                itemCategoryMapper.updateById(l2);
            }
        }
    }
}
