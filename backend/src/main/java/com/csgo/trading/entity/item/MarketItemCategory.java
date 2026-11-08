package com.csgo.trading.entity.item;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 市场目录饰品与分类的多对多关联，对应表 {@code market_item_category}。
 * <p>
 * 一条目录饰品可以同时属于多个分类。购入搜索、库存和平台监控按这张表筛选，
 * {@code market_item} 上的一二级分类字段只作为导入时的兜底。
 * </p>
 */
@Data
@TableName("market_item_category")
public class MarketItemCategory {
    /** 关联主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 市场目录主键，对应 {@link MarketItem#id} */
    private Long marketItemId;
    /** 分类主键，对应 {@link ItemCategory#id} */
    private Long categoryId;
    /** 建立关联的时间 */
    private LocalDateTime createTime;
}
