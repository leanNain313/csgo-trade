package com.csgo.trading.service.item.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.config.properties.CacheProperties;
import com.csgo.trading.entity.item.ItemCategory;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.entity.item.MarketItemCategory;
import com.csgo.trading.mapper.item.ItemCategoryMapper;
import com.csgo.trading.mapper.item.MarketItemCategoryMapper;
import com.csgo.trading.mapper.item.MarketItemMapper;
import com.csgo.trading.service.item.CatalogCacheService;
import com.csgo.trading.service.item.ItemCategoryService;
import com.csgo.trading.vo.item.ItemCategoryVO;
import com.csgo.trading.vo.item.MarketItemVO;
import com.fasterxml.jackson.core.type.TypeReference;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * CSGO 饰品分类管理实现，维护分类树、分类列表，以及目录饰品的多对多关联。
 * 读路径优先 CatalogCacheService / Redis CATEGORY_TREE；写路径 evictCategoryCache 并 warmCategories。
 */
@Service
@RequiredArgsConstructor
public class ItemCategoryServiceImpl implements ItemCategoryService {

    private final ItemCategoryMapper itemCategoryMapper;
    private final MarketItemCategoryMapper marketItemCategoryMapper;
    private final MarketItemMapper marketItemMapper;
    private final RedisCacheService cacheService;
    private final CacheProperties cacheProperties;
    private final CatalogCacheService catalogCacheService;

    /**
     * 获取分类树，优先 catalog 缓存，其次 Redis CATEGORY_TREE，最后 DB 构建并回填。
     * @return 一级分类树含 children
     */
    @Override
    public List<ItemCategoryVO> getTree() {
        List<ItemCategoryVO> cached = catalogCacheService.getCategoryTree();
        if (!cached.isEmpty()) {
            return cached;
        }
        return cacheService.get(CacheKeys.CATEGORY_TREE, new TypeReference<List<ItemCategoryVO>>() {})
                .orElseGet(() -> {
                    List<ItemCategoryVO> tree = loadTree();
                    cacheService.set(CacheKeys.CATEGORY_TREE, tree,
                            cacheProperties.getCategoryTtlHours(), TimeUnit.HOURS);
                    return tree;
                });
    }

    /**
     * 查询二级分类列表，缓存键 categoryLevel2(parentId)。
     * @param parentId 一级分类 ID，可为空
     * @return 二级分类 VO 列表
     */
    @Override
    public List<ItemCategoryVO> listLevel2(Long parentId) {
        String key = CacheKeys.categoryLevel2(parentId);
        return cacheService.get(key, new TypeReference<List<ItemCategoryVO>>() {})
                .orElseGet(() -> {
                    List<ItemCategoryVO> list = loadLevel2(parentId);
                    cacheService.set(key, list, cacheProperties.getCategoryTtlHours(), TimeUnit.HOURS);
                    return list;
                });
    }

    /**
     * 新增分类。没有上级时作为一级，有上级时层级为上级加一。
     * @param vo 分类名称、上级和排序
     * @throws RuntimeException 名称为空或上级不存在
     */
    @Override
    public void save(ItemCategoryVO vo) {
        ItemCategory cat = buildCategory(vo, null);
        itemCategoryMapper.insert(cat);
        evictCategoryCache();
    }

    /**
     * 更新分类名称、上级和排序。上级可以清空，从而变成一级分类。
     * @param vo 含 id 的分类信息
     * @throws RuntimeException 分类不存在、上级不合法
     */
    @Override
    public void update(ItemCategoryVO vo) {
        if (vo == null || vo.getId() == null || itemCategoryMapper.selectById(vo.getId()) == null) {
            throw new RuntimeException("分类不存在");
        }
        ItemCategory cat = buildCategory(vo, vo.getId());
        itemCategoryMapper.update(null, new LambdaUpdateWrapper<ItemCategory>()
                .eq(ItemCategory::getId, vo.getId())
                .set(ItemCategory::getCategoryName, cat.getCategoryName())
                .set(ItemCategory::getSortOrder, cat.getSortOrder())
                .set(ItemCategory::getParentId, cat.getParentId())
                .set(ItemCategory::getLevel, cat.getLevel()));
        refreshChildLevels(vo.getId(), cat.getLevel());
        evictCategoryCache();
    }

    /**
     * 删除没有下级、也没有关联饰品的分类。
     * @param id 分类主键
     * @throws RuntimeException 仍有下级或已关联饰品
     */
    @Override
    public void delete(Long id) {
        Long childCount = itemCategoryMapper.selectCount(new LambdaQueryWrapper<ItemCategory>()
                .eq(ItemCategory::getParentId, id));
        if (childCount != null && childCount > 0) {
            throw new RuntimeException("请先删除下级分类");
        }
        Long linkCount = marketItemCategoryMapper.selectCount(new LambdaQueryWrapper<MarketItemCategory>()
                .eq(MarketItemCategory::getCategoryId, id));
        if (linkCount != null && linkCount > 0) {
            throw new RuntimeException("请先取消已关联的饰品");
        }
        itemCategoryMapper.deleteById(id);
        evictCategoryCache();
    }

    /**
     * 差量合并：只补发起方还没有的饰品关联，然后删除被并入分类。
     * 若被并入分类是发起方的上级，先把发起方挂到原上级，避免下级改挂时成环。
     * @param keeperId 发起合并、最终保留的分类
     * @param absorbedId 被并入并删除的分类
     * @throws RuntimeException 分类不存在，或试图和自己合并
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void merge(Long keeperId, Long absorbedId) {
        if (keeperId == null || absorbedId == null) {
            throw new RuntimeException("请选择要合并的分类");
        }
        if (keeperId.equals(absorbedId)) {
            throw new RuntimeException("不能和自己合并");
        }
        ItemCategory keeper = itemCategoryMapper.selectById(keeperId);
        ItemCategory absorbed = itemCategoryMapper.selectById(absorbedId);
        if (keeper == null || absorbed == null) {
            throw new RuntimeException("分类不存在");
        }
        marketItemCategoryMapper.copyMissingLinks(absorbedId, keeperId);
        if (isDescendant(absorbedId, keeperId)) {
            int level = 1;
            if (absorbed.getParentId() != null) {
                ItemCategory parent = itemCategoryMapper.selectById(absorbed.getParentId());
                level = parent == null || parent.getLevel() == null ? 1 : parent.getLevel() + 1;
            }
            itemCategoryMapper.update(null, new LambdaUpdateWrapper<ItemCategory>()
                    .eq(ItemCategory::getId, keeperId)
                    .set(ItemCategory::getParentId, absorbed.getParentId())
                    .set(ItemCategory::getLevel, level));
            keeper = itemCategoryMapper.selectById(keeperId);
        }
        itemCategoryMapper.update(null, new LambdaUpdateWrapper<ItemCategory>()
                .eq(ItemCategory::getParentId, absorbedId)
                .set(ItemCategory::getParentId, keeperId));
        refreshChildLevels(keeperId, keeper.getLevel() == null ? 1 : keeper.getLevel());
        if (keeper.getLegacyItemTypeId() == null && absorbed.getLegacyItemTypeId() != null) {
            itemCategoryMapper.update(null, new LambdaUpdateWrapper<ItemCategory>()
                    .eq(ItemCategory::getId, absorbedId)
                    .set(ItemCategory::getLegacyItemTypeId, null));
            itemCategoryMapper.update(null, new LambdaUpdateWrapper<ItemCategory>()
                    .eq(ItemCategory::getId, keeperId)
                    .set(ItemCategory::getLegacyItemTypeId, absorbed.getLegacyItemTypeId()));
        }
        marketItemCategoryMapper.delete(new LambdaQueryWrapper<MarketItemCategory>()
                .eq(MarketItemCategory::getCategoryId, absorbedId));
        delete(absorbedId);
    }

    /**
     * 将 ItemType 唯一绑定到二级分类：先解绑其他二级分类上的同 itemTypeId，再写入目标分类。
     * @param itemTypeId 遗留类型 ID
     * @param categoryL2Id 目标二级分类 ID
     * @throws RuntimeException 分类不存在
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindLegacyType(Long itemTypeId, Long categoryL2Id) {
        itemCategoryMapper.update(null, new LambdaUpdateWrapper<ItemCategory>()
                .eq(ItemCategory::getLegacyItemTypeId, itemTypeId)
                .set(ItemCategory::getLegacyItemTypeId, null));
        ItemCategory cat = itemCategoryMapper.selectById(categoryL2Id);
        if (cat == null) {
            throw new RuntimeException("分类不存在");
        }
        cat.setLegacyItemTypeId(itemTypeId);
        itemCategoryMapper.updateById(cat);
        evictCategoryCache();
    }

    /**
     * 分页查询分类，名称关键字会去掉首尾空白。
     * @param current 页码
     * @param size 每页条数
     * @param keyword 名称关键字
     * @return 分页结果
     */
    @Override
    public PageResult<ItemCategoryVO> page(Long current, Long size, String keyword) {
        long pageNo = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 20L : size;
        Page<ItemCategoryVO> page = new Page<>(pageNo, pageSize);
        itemCategoryMapper.selectPageVO(page, StrUtil.trim(keyword));
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, pageSize);
    }

    /**
     * 关联弹窗的目录分页。分类不存在时直接拒绝。
     * @param categoryId 分类 ID
     * @param current 页码
     * @param size 每页条数
     * @param keyword 饰品名称
     * @param linkedOnly 只看已关联
     * @return 目录分页，含 linked 标记
     */
    @Override
    public PageResult<MarketItemVO> pageItems(Long categoryId, Long current, Long size, String keyword, Boolean linkedOnly) {
        if (itemCategoryMapper.selectById(categoryId) == null) {
            throw new RuntimeException("分类不存在");
        }
        long pageNo = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 10L : size;
        Page<MarketItemVO> page = new Page<>(pageNo, pageSize);
        String text = StrUtil.trim(keyword);
        marketItemCategoryMapper.selectItemPage(page, categoryId, StrUtil.isBlank(text) ? null : text, linkedOnly);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, pageSize);
    }

    /**
     * 勾选关联或取消关联。重复勾选不会插入第二行。
     * @param categoryId 分类 ID
     * @param marketItemId 目录饰品主键
     * @param linked 是否关联
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setItemLinked(Long categoryId, Long marketItemId, boolean linked) {
        if (itemCategoryMapper.selectById(categoryId) == null) {
            throw new RuntimeException("分类不存在");
        }
        MarketItem marketItem = marketItemMapper.selectById(marketItemId);
        if (marketItem == null) {
            throw new RuntimeException("饰品不存在");
        }
        if (linked) {
            marketItemCategoryMapper.insertIgnore(marketItemId, categoryId);
            return;
        }
        marketItemCategoryMapper.delete(new LambdaQueryWrapper<MarketItemCategory>()
                .eq(MarketItemCategory::getMarketItemId, marketItemId)
                .eq(MarketItemCategory::getCategoryId, categoryId));
    }

    /**
     * 补齐导入或改分类时的关联，不删除已有的其它分类。
     * @param marketItemId 目录饰品主键
     * @param categoryIds 要确保存在的分类
     */
    @Override
    public void ensureLinks(Long marketItemId, Collection<Long> categoryIds) {
        if (marketItemId == null || CollUtil.isEmpty(categoryIds)) {
            return;
        }
        for (Long categoryId : categoryIds) {
            if (categoryId != null) {
                marketItemCategoryMapper.insertIgnore(marketItemId, categoryId);
            }
        }
    }

    /**
     * 展开选中分类及其全部下级。分类表不大，每次从数据库读取父子关系。
     * @param categoryIds 选中的分类
     * @return 自身加下级
     */
    @Override
    public List<Long> expandWithDescendants(Collection<Long> categoryIds) {
        if (CollUtil.isEmpty(categoryIds)) {
            return List.of();
        }
        Map<Long, List<Long>> children = itemCategoryMapper.selectList(null).stream()
                .filter(item -> item.getParentId() != null)
                .collect(Collectors.groupingBy(ItemCategory::getParentId,
                        Collectors.mapping(ItemCategory::getId, Collectors.toList())));
        Set<Long> result = new LinkedHashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>();
        for (Long categoryId : categoryIds) {
            if (categoryId != null) {
                queue.add(categoryId);
            }
        }
        while (!queue.isEmpty()) {
            Long current = queue.poll();
            if (!result.add(current)) {
                continue;
            }
            for (Long childId : children.getOrDefault(current, List.of())) {
                queue.add(childId);
            }
        }
        return new ArrayList<>(result);
    }

    /**
     * 已关联分类中取一条二级分类。同级按排序和 ID 取第一条。
     * @param marketItemId 目录饰品主键
     * @return 二级分类 ID，没有则为 null
     */
    @Override
    public Long resolveLinkedLevel2Id(Long marketItemId) {
        if (marketItemId == null) {
            return null;
        }
        for (ItemCategory category : marketItemCategoryMapper.selectCategories(marketItemId)) {
            if (category.getLevel() != null && category.getLevel() == 2) {
                return category.getId();
            }
        }
        return null;
    }

    /**
     * 从关联分类上的旧类型绑定解析 itemTypeId，层级高的优先。
     * @param marketItemId 目录饰品主键
     * @param fallbackTypeId 调用方传入的旧类型
     * @return 旧类型 ID，最终兜底为 1
     */
    @Override
    public Long resolveLegacyItemTypeId(Long marketItemId, Long fallbackTypeId) {
        if (marketItemId != null) {
            for (ItemCategory category : marketItemCategoryMapper.selectCategories(marketItemId)) {
                if (category.getLegacyItemTypeId() != null) {
                    return category.getLegacyItemTypeId();
                }
            }
        }
        return fallbackTypeId != null ? fallbackTypeId : 1L;
    }

    /**
     * 从 DB 构建分类树，任意层级都会挂到上级的 children。
     * @return 一级根节点列表
     */
    private List<ItemCategoryVO> loadTree() {
        List<ItemCategory> all = itemCategoryMapper.selectList(
                new LambdaQueryWrapper<ItemCategory>().orderByAsc(ItemCategory::getSortOrder, ItemCategory::getId));
        List<ItemCategoryVO> vos = all.stream().map(this::toVO).collect(Collectors.toList());
        Map<Long, List<ItemCategoryVO>> childrenMap = vos.stream()
                .filter(v -> v.getParentId() != null)
                .collect(Collectors.groupingBy(ItemCategoryVO::getParentId));
        List<ItemCategoryVO> roots = vos.stream().filter(v -> v.getLevel() != null && v.getLevel() == 1).collect(Collectors.toList());
        attachChildren(roots, childrenMap);
        return roots;
    }

    /**
     * 按 parentId 把子节点挂到每一层，避免只保留一级的直接下级。
     * @param nodes 当前层节点
     * @param childrenMap 上级 ID 到子节点
     */
    private void attachChildren(List<ItemCategoryVO> nodes, Map<Long, List<ItemCategoryVO>> childrenMap) {
        for (ItemCategoryVO node : nodes) {
            List<ItemCategoryVO> children = childrenMap.getOrDefault(node.getId(), new ArrayList<>());
            node.setChildren(children);
            attachChildren(children, childrenMap);
        }
    }

    /**
     * 按 parentId 可选过滤加载二级分类。
     * @param parentId 一级分类 ID
     * @return 二级分类 VO 列表
     */
    private List<ItemCategoryVO> loadLevel2(Long parentId) {
        LambdaQueryWrapper<ItemCategory> wrapper = new LambdaQueryWrapper<ItemCategory>()
                .eq(ItemCategory::getLevel, 2)
                .orderByAsc(ItemCategory::getCategoryName);
        if (parentId != null) {
            wrapper.eq(ItemCategory::getParentId, parentId);
        }
        return itemCategoryMapper.selectList(wrapper).stream().map(this::toVO).collect(Collectors.toList());
    }

    /**
     * 组装待写入的分类。上级不能是自己，也不能是自己的下级。
     * @param vo 请求内容
     * @param selfId 更新时的当前分类 ID，新增时为 null
     * @return 尚未设置主键的实体
     */
    private ItemCategory buildCategory(ItemCategoryVO vo, Long selfId) {
        if (vo == null || StrUtil.isBlank(vo.getCategoryName())) {
            throw new RuntimeException("分类名称不能为空");
        }
        ItemCategory cat = new ItemCategory();
        cat.setCategoryName(StrUtil.trim(vo.getCategoryName()));
        cat.setSortOrder(vo.getSortOrder() == null ? 0 : vo.getSortOrder());
        if (vo.getParentId() == null) {
            cat.setLevel(1);
            return cat;
        }
        if (selfId != null && selfId.equals(vo.getParentId())) {
            throw new RuntimeException("上级分类不能是自己");
        }
        ItemCategory parent = itemCategoryMapper.selectById(vo.getParentId());
        if (parent == null) {
            throw new RuntimeException("上级分类不存在");
        }
        if (selfId != null && isDescendant(selfId, parent.getId())) {
            throw new RuntimeException("上级分类不能是当前分类的下级");
        }
        cat.setParentId(parent.getId());
        cat.setLevel(parent.getLevel() == null ? 2 : parent.getLevel() + 1);
        return cat;
    }

    /**
     * 上级层级变化后，把下级的 level 改成父级加一。
     * @param parentId 刚更新过的分类
     * @param parentLevel 它的新层级
     */
    private void refreshChildLevels(Long parentId, int parentLevel) {
        List<ItemCategory> children = itemCategoryMapper.selectList(new LambdaQueryWrapper<ItemCategory>()
                .eq(ItemCategory::getParentId, parentId));
        for (ItemCategory child : children) {
            int level = parentLevel + 1;
            if (child.getLevel() == null || child.getLevel() != level) {
                itemCategoryMapper.update(null, new LambdaUpdateWrapper<ItemCategory>()
                        .eq(ItemCategory::getId, child.getId())
                        .set(ItemCategory::getLevel, level));
            }
            refreshChildLevels(child.getId(), level);
        }
    }

    /**
     * 判断 nodeId 是否位于 ancestorId 之下（含自身）。
     * @param ancestorId 可能的上级
     * @param nodeId 待检查节点
     * @return 沿父链能走到 ancestorId 时为 true
     */
    private boolean isDescendant(Long ancestorId, Long nodeId) {
        Long current = nodeId;
        int guard = 0;
        while (current != null && guard++ < 32) {
            if (ancestorId.equals(current)) {
                return true;
            }
            ItemCategory node = itemCategoryMapper.selectById(current);
            current = node == null ? null : node.getParentId();
        }
        return false;
    }

    /**
     * 分类结构变化后清缓存并预热分类树。关联饰品的勾选不走这里。
     */
    private void evictCategoryCache() {
        cacheService.evictCategoryCache();
        catalogCacheService.warmCategories();
    }

    /**
     * 实体转 VO。
     * @param category 分类实体
     * @return 视图对象
     */
    private ItemCategoryVO toVO(ItemCategory category) {
        ItemCategoryVO vo = new ItemCategoryVO();
        vo.setId(category.getId());
        vo.setParentId(category.getParentId());
        vo.setLevel(category.getLevel());
        vo.setCategoryName(category.getCategoryName());
        vo.setLegacyItemTypeId(category.getLegacyItemTypeId());
        vo.setSortOrder(category.getSortOrder());
        return vo;
    }
}
