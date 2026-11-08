package com.csgo.trading.vo.item;

import lombok.Data;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 饰品分类树节点视图对象。
 * <p>
 * 将 {@link com.csgo.trading.entity.item.ItemCategory} 转换为前端树形组件
 * 所需格式，通过 {@link #children} 递归嵌套子分类，用于分类选择器、
 * 市场目录侧边栏等 UI 组件。
 * </p>
 */

@Data

@Schema(description = "饰品分类树节点视图对象")
public class ItemCategoryVO {

    /** 分类 ID */
    @Schema(description = "分类 ID")
    private Long id;
    /** 父分类 ID */
    @Schema(description = "父分类 ID")
    private Long parentId;
    /** 分类层级：1=一级，2=二级 */
    @Schema(description = "分类层级：1=一级，2=二级")
    private Integer level;
    /** 分类名称 */
    @Schema(description = "分类名称")
    private String categoryName;
    /** 关联的旧版 {@link com.csgo.trading.entity.item.ItemType#id} */
    @Schema(description = "关联的旧版 id")
    private Long legacyItemTypeId;
    /** 同级排序权重 */
    @Schema(description = "同级排序权重")
    private Integer sortOrder;
    /** 上级分类名称，分页列表展示用 */
    @Schema(description = "上级分类名称，分页列表展示用")
    private String parentName;
    /** 直接关联的市场目录饰品数量 */
    @Schema(description = "直接关联的市场目录饰品数量")
    private Long itemCount;
    /** 子分类列表，构建树形结构 */
    @Schema(description = "子分类列表，构建树形结构")
    private java.util.List<ItemCategoryVO> children;
}
