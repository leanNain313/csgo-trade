package com.csgo.trading.mapper.item;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.csgo.trading.entity.item.MarketItem;

import com.csgo.trading.vo.item.MarketItemVO;

import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 市场饰品目录数据访问层，映射数据库表 {@code market_item} 至实体 {@link MarketItem}。
 * <p>
 * 继承 MyBatis-Plus {@link BaseMapper} 提供基础 CRUD，并扩展联表分类名称查询、
 * 关键词联想与分页检索方法，支撑购入页面的饰品搜索与市场目录管理。
 * 典型用法：由 {@link com.csgo.trading.service.item.impl.MarketItemServiceImpl} 及
 * 目录导入服务注入调用。
 * </p>
 */

@Mapper

public interface MarketItemMapper extends BaseMapper<MarketItem> {

    /**
     * 按关键词联想搜索市场饰品，用于购入页面的自动补全。
     * @param keyword     搜索关键词（匹配名称或 marketHashName）
     * @param categoryIds 已展开的分类 ID，空表示不限；命中自身或下级即算
     * @param limit       返回条数上限
     * @return 匹配的市场饰品视图列表，含全部分类名称
     */

    List<MarketItemVO> suggest(@Param("keyword") String keyword, @Param("categoryIds") List<Long> categoryIds, @Param("limit") int limit);

    /**
     * 分页检索市场饰品目录，支持多维度筛选。
     * @param page         MyBatis-Plus 分页对象
     * @param keyword     名称关键词，null 表示不限
     * @param categoryIds 已展开的分类 ID，空表示不限
     * @param status      目录状态筛选（1=有效，0=禁用），null 表示不限
     * @return 当前页的市场饰品视图列表
     */

    Page<MarketItemVO> selectPageVO(Page<MarketItemVO> page,

                                    @Param("keyword") String keyword,

                                    @Param("categoryIds") List<Long> categoryIds,

                                    @Param("status") Integer status);

}

