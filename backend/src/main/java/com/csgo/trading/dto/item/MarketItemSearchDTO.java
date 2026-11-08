package com.csgo.trading.dto.item;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 市场饰品搜索/筛选条件 DTO。
 * <p>
 * 用于市场目录检索时的多维度过滤条件，支持按 CSQAQ ID、名称、
 * 分类、磨损等级及 StatTrak 属性等字段组合查询 {@link com.csgo.trading.entity.item.MarketItem}。
 * </p>
 */
@Data
@Schema(description = "市场饰品搜索/筛选条件 DTO")
public class MarketItemSearchDTO {
    /** 系统内部目录 ID */
    @Schema(description = "系统内部目录 ID")
    private Long id;
    /** CSQAQ 平台饰品 good_id */
    @Schema(description = "CSQAQ 平台饰品 good_id")
    private Integer goodId;
    /** 饰品中文名称（支持模糊匹配） */
    @Schema(description = "饰品中文名称（支持模糊匹配）")
    private String name;
    /** Steam 市场哈希名 */
    @Schema(description = "Steam 市场哈希名")
    private String marketHashName;
    /** 饰品缩略图 URL */
    @Schema(description = "饰品缩略图 URL")
    private String imageUrl;
    /** 一级分类 ID 筛选条件 */
    @Schema(description = "一级分类 ID 筛选条件")
    private Long categoryL1Id;
    /** 二级分类 ID 筛选条件 */
    @Schema(description = "二级分类 ID 筛选条件")
    private Long categoryL2Id;
    /** 磨损等级筛选条件，如「久经沙场」 */
    @Schema(description = "磨损等级筛选条件，如「久经沙场」")
    private String wearLevel;
    /** StatTrak 筛选：1=仅 StatTrak，0=仅普通版 */
    @Schema(description = "StatTrak 筛选：1=仅 StatTrak，0=仅普通版")
    private Integer isStattrak;
}
