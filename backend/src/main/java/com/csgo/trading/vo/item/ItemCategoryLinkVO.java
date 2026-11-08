package com.csgo.trading.vo.item;

import lombok.Data;

/**
 * 目录饰品与分类的一条关联，用于把库存按 goodId 带回全部分类。
 */
@Data
public class ItemCategoryLinkVO {
    /** CSQAQ good_id */
    private Integer goodId;
    /** 分类 ID */
    private Long categoryId;
    /** 分类名称 */
    private String categoryName;
    /** 上级分类 ID */
    private Long parentId;
    /** 分类层级 */
    private Integer level;
}
