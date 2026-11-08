package com.csgo.trading.service.item.impl;

import com.csgo.trading.entity.item.ItemType;
import com.csgo.trading.mapper.item.ItemTypeMapper;
import com.csgo.trading.service.item.ItemTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 遗留饰品类型（ItemType）CRUD 实现，直写 item_type 表。
 * 新购入流程以 ItemCategory 为主，ItemType 通过分类 legacyItemTypeId 映射兼容历史统计。
 */
@Service
@RequiredArgsConstructor
public class ItemTypeServiceImpl implements ItemTypeService {

    private final ItemTypeMapper itemTypeMapper;

    /**
     * 查询全部遗留饰品类型，无缓存。
     * @return 饰品类型实体列表
     */
    @Override
    public List<ItemType> list() {
        return itemTypeMapper.selectList(null);
    }

    /**
     * 插入新的遗留饰品类型记录。
     * @param itemType 待插入实体
     */
    @Override
    public void save(ItemType itemType) {
        itemTypeMapper.insert(itemType);
    }

    /**
     * 按主键更新遗留饰品类型。
     * @param itemType 含 id 的实体
     */
    @Override
    public void update(ItemType itemType) {
        itemTypeMapper.updateById(itemType);
    }

    /**
     * 按主键删除遗留饰品类型。
     * @param id 类型主键
     */
    @Override
    public void delete(Long id) {
        itemTypeMapper.deleteById(id);
    }
}
