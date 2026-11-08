package com.csgo.trading.entity.item;

import com.baomidou.mybatisplus.annotation.IdType;

import com.baomidou.mybatisplus.annotation.TableId;

import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 饰品分类实体，对应数据库表 {@code item_category}。
 * <p>
 * 采用两级树形结构对 CSGO 饰品进行归类（如「步枪 → AK-47」），
 * 用于市场目录浏览、购入时的分类筛选，以及统计报表中按品类聚合盈亏。
 * 通过 {@link #parentId} 与 {@link #level} 构建父子层级关系。
 * </p>
 */

@Data

@TableName("item_category")

@Schema(description = "饰品分类实体，对应数据库表 item_category")
public class ItemCategory {

    /** 分类主键 ID，自增 */
    @Schema(description = "分类主键 ID，自增")
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 父分类 ID；一级分类的 parentId 为 0 或 null */
    @Schema(description = "父分类 ID；一级分类的 parentId 为 0 或 null")
    private Long parentId;
    /** 分类层级：1=一级分类，2=二级分类 */
    @Schema(description = "分类层级：1=一级分类，2=二级分类")
    private Integer level;
    /** 分类名称，如「步枪」「AK-47」 */
    @Schema(description = "分类名称，如「步枪」「AK-47」")
    private String categoryName;
    /** 关联的旧版 {@link ItemType#id}，用于数据迁移兼容 */
    @Schema(description = "关联的旧版 id，用于数据迁移兼容")
    private Long legacyItemTypeId;
    /** 同级分类下的排序权重，数值越小越靠前 */
    @Schema(description = "同级分类下的排序权重，数值越小越靠前")
    private Integer sortOrder;
    /** 分类创建时间 */
    @Schema(description = "分类创建时间")
    private LocalDateTime createTime;
    /** 分类最后更新时间 */
    @Schema(description = "分类最后更新时间")
    private LocalDateTime updateTime;
}
