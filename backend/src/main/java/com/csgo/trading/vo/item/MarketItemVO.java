package com.csgo.trading.vo.item;

import lombok.Data;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 市场饰品目录视图对象。
 * <p>
 * 在 {@link com.csgo.trading.entity.item.MarketItem} 基础上补充一级/二级分类名称，
 * 用于市场目录浏览、购入时的饰品搜索与自动补全展示。
 * </p>
 */

@Data

@Schema(description = "市场饰品目录视图对象")
public class MarketItemVO {

    /** 系统内部目录 ID */
    @Schema(description = "系统内部目录 ID")
    private Long id;
    /** CSQAQ 平台饰品 good_id */
    @Schema(description = "CSQAQ 平台饰品 good_id")
    private Integer goodId;
    /** 饰品中文显示名称 */
    @Schema(description = "饰品中文显示名称")
    private String name;
    /** Steam 市场哈希名 */
    @Schema(description = "Steam 市场哈希名")
    private String marketHashName;
    /** 饰品缩略图 URL */
    @Schema(description = "饰品缩略图 URL")
    private String imageUrl;
    /** 一级分类 ID */
    @Schema(description = "一级分类 ID")
    private Long categoryL1Id;
    /** 二级分类 ID */
    @Schema(description = "二级分类 ID")
    private Long categoryL2Id;
    /** 一级分类名称，如「步枪」 */
    @Schema(description = "一级分类名称，如「步枪」")
    private String categoryL1Name;
    /** 二级分类名称，如「AK-47」 */
    @Schema(description = "二级分类名称，如「AK-47」")
    private String categoryL2Name;
    /** 全部分类名称，多个用顿号拼接 */
    @Schema(description = "全部分类名称，多个用顿号拼接")
    private String categoryNames;
    /** 当前分类是否已关联该饰品：1=已关联，0=未关联，仅关联弹窗返回 */
    @Schema(description = "当前分类是否已关联该饰品：1=已关联，0=未关联")
    private Integer linked;
    /** 磨损等级 */
    @Schema(description = "磨损等级")
    private String wearLevel;
    /** 是否为 StatTrak：1=是，0=否 */
    @Schema(description = "是否为 StatTrak：1=是，0=否")
    private Integer isStattrak;
    /** 目录条目状态：1=有效，0=禁用 */
    @Schema(description = "目录条目状态：1=有效，0=禁用")
    private Integer status;
    /** 目录条目最后更新时间 */
    @Schema(description = "目录条目最后更新时间")
    private LocalDateTime updateTime;
}
