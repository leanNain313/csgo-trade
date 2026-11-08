package com.csgo.trading.mapper.item;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.entity.item.ItemCategory;
import com.csgo.trading.vo.item.ItemCategoryVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 饰品分类数据访问层，映射数据库表 {@code item_category} 至实体 {@link ItemCategory}。
 * 继承 MyBatis-Plus {@link BaseMapper} 提供标准 CRUD，分页查询带上级名称和直接关联的饰品数。
 */
@Mapper
public interface ItemCategoryMapper extends BaseMapper<ItemCategory> {
    /**
     * 分页查询分类，可按名称模糊搜索。
     * @param page 分页对象
     * @param keyword 分类名称关键字，可空
     * @return 当前页分类视图
     */
    Page<ItemCategoryVO> selectPageVO(Page<ItemCategoryVO> page, @Param("keyword") String keyword);
}
