package com.csgo.trading.mapper.item;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.entity.item.ItemCategory;
import com.csgo.trading.entity.item.MarketItemCategory;
import com.csgo.trading.vo.item.ItemCategoryLinkVO;
import com.csgo.trading.vo.item.MarketItemVO;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 市场目录饰品与分类关联表 {@code market_item_category} 的数据访问。
 * 供分类管理勾选饰品、目录导入补关联，以及库存按 goodId 回填全部分类。
 */
@Mapper
public interface MarketItemCategoryMapper extends BaseMapper<MarketItemCategory> {
    /**
     * 写入一条关联。已存在时忽略，避免重复勾选报错。
     * @param marketItemId 目录饰品主键
     * @param categoryId 分类主键
     * @return 新插入为 1，已存在为 0
     */
    @Insert("INSERT IGNORE INTO market_item_category (market_item_id, category_id) VALUES (#{marketItemId}, #{categoryId})")
    int insertIgnore(@Param("marketItemId") Long marketItemId, @Param("categoryId") Long categoryId);

    /**
     * 把来源分类上发起方还没有的饰品关联补过去。已存在的组合会被忽略。
     * @param absorbedId 被并入的分类
     * @param keeperId 保留的分类
     * @return 新补上的关联行数
     */
    @Insert("INSERT IGNORE INTO market_item_category (market_item_id, category_id) "
            + "SELECT market_item_id, #{keeperId} FROM ("
            + "SELECT market_item_id FROM market_item_category WHERE category_id = #{absorbedId}"
            + ") src")
    int copyMissingLinks(@Param("absorbedId") Long absorbedId, @Param("keeperId") Long keeperId);

    /**
     * 查询某目录饰品已关联的分类，层级高的排在前面，便于优先取二级分类。
     * @param marketItemId 目录饰品主键
     * @return 分类实体列表
     */
    List<ItemCategory> selectCategories(@Param("marketItemId") Long marketItemId);

    /**
     * 按 goodId 批量查询关联分类，给库存分组回填。
     * @param goodIds CSQAQ good_id 集合
     * @return 关联行
     */
    List<ItemCategoryLinkVO> selectLinksByGoodIds(@Param("goodIds") Collection<Integer> goodIds);

    /**
     * 分类关联弹窗里的目录分页。可按名称搜索，也可只看已关联。
     * @param page 分页对象
     * @param categoryId 当前分类
     * @param keyword 名称关键字，可空
     * @param linkedOnly 为 true 时只返回已关联饰品
     * @return 分页结果
     */
    Page<MarketItemVO> selectItemPage(Page<MarketItemVO> page,
                                      @Param("categoryId") Long categoryId,
                                      @Param("keyword") String keyword,
                                      @Param("linkedOnly") Boolean linkedOnly);
}
