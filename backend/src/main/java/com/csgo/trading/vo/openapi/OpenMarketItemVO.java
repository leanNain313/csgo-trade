package com.csgo.trading.vo.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 开放平台饰品目录条目。
 * <p>
 * 只暴露调用方查询单品 K 线需要的公开字段，不含目录内部主键、启用状态和用户持仓成本。
 * </p>
 */
@Data
@Schema(description = "开放平台饰品目录条目")
public class OpenMarketItemVO {
    /** CSQAQ 饰品 good_id */
    @Schema(description = "CSQAQ 饰品 good_id")
    private Integer goodId;
    /** 中文名 */
    @Schema(description = "中文名")
    private String name;
    /** Steam 市场哈希名 */
    @Schema(description = "Steam 市场哈希名")
    private String marketHashName;
    /** 缩略图 */
    @Schema(description = "缩略图")
    private String imageUrl;
    /** 一级分类名称 */
    @Schema(description = "一级分类名称")
    private String categoryL1Name;
    /** 二级分类名称 */
    @Schema(description = "二级分类名称")
    private String categoryL2Name;
    /** 磨损 */
    @Schema(description = "磨损")
    private String wearLevel;
}
