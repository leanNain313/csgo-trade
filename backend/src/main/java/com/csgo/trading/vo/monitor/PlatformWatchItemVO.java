package com.csgo.trading.vo.monitor;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 平台关注列表一行。同一 good_id 只出现一次。
 */
@Data
@Schema(description = "平台关注列表一行")
public class PlatformWatchItemVO {
    /** CSQAQ 饰品 good_id */
    @Schema(description = "CSQAQ 饰品 good_id")
    private Integer goodId;
    /** 中文名 */
    @Schema(description = "中文名")
    private String name;
    /** 英文名 */
    @Schema(description = "英文名")
    private String marketHashName;
    /** 图片 */
    @Schema(description = "图片")
    private String imageUrl;
    /** 磨损 */
    @Schema(description = "磨损")
    private String wearLevel;
    /** 一级分类 ID */
    @Schema(description = "一级分类 ID")
    private Long categoryL1Id;
    /** 二级分类 ID */
    @Schema(description = "二级分类 ID")
    private Long categoryL2Id;
    /** 一级分类名称 */
    @Schema(description = "一级分类名称")
    private String categoryL1Name;
    /** 二级分类名称 */
    @Schema(description = "二级分类名称")
    private String categoryL2Name;
    /** 全部分类名称，多个用顿号拼接 */
    @Schema(description = "全部分类名称，多个用顿号拼接")
    private String categoryNames;
    /** 关注该饰品的用户数，平台自身算 1 个 */
    @Schema(description = "关注该饰品的用户数，平台自身算 1 个")
    private Long followerCount;
    /** 1 表示平台自己的关注记录里有这件饰品 */
    @Schema(description = "1 表示平台自己的关注记录里有这件饰品")
    private Integer platformWatching;
}
