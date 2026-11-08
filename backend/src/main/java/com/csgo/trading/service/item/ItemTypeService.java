package com.csgo.trading.service.item;

import com.csgo.trading.entity.item.ItemType;

import java.util.List;

/**
 * 饰品类型（ItemType）管理服务接口，维护 CSGO 饰品分类的遗留维度。
 * 新系统以 ItemCategory 一二级分类为主，ItemType 通过 legacyItemTypeId 映射兼容历史数据与统计维度。
 */
public interface ItemTypeService {
    /**
     * 查询全部饰品类型列表，用于遗留类型下拉选择或管理后台维护。
     * 直接读取 item_type 表全量记录，无缓存。
     * @return 饰品类型实体列表
     */
    List<ItemType> list();

    /**
     * 新增饰品类型记录，用于管理员扩展遗留分类维度。
     * @param itemType 待插入的饰品类型实体（含类型名称等字段）
     */
    void save(ItemType itemType);

    /**
     * 更新已有饰品类型信息。
     * @param itemType 含主键 id 及待更新字段的饰品类型实体
     */
    void update(ItemType itemType);

    /**
     * 按主键删除饰品类型记录。
     * @param id 饰品类型主键 ID
     */
    void delete(Long id);
}
