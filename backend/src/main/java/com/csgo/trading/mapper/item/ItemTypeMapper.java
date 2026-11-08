package com.csgo.trading.mapper.item;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.item.ItemType;

/**
 * 饰品类型（遗留分类）数据访问层，映射数据库表 {@code item_type} 至实体 {@link ItemType}。
 * <p>
 * 继承 MyBatis-Plus {@link BaseMapper} 提供标准 CRUD 操作。该表为早期扁平分类体系，
 * 新功能已迁移至 {@link ItemCategory}，本 Mapper 主要用于兼容旧数据关联及历史交易筛选。
 * 典型用法：由交易查询、库存筛选等 Service 在需要按旧版类型过滤时注入调用。
 * </p>
 */
public interface ItemTypeMapper extends BaseMapper<ItemType> {
}
