package com.csgo.trading.vo.trade;

import lombok.Data;

import java.math.BigDecimal;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 库存分组汇总视图对象。
 * <p>
 * 将同一 CSQAQ goodId 下的多件持有中饰品聚合为一组，展示总数量、
 * 总购入成本、平均购入价、当前市价及合计未实现盈亏，用于库存页面的
 * 分组视图。
 * </p>
 */

@Data

@Schema(description = "库存分组汇总视图对象")
public class InventoryGroupVO {

    /** CSQAQ 平台饰品 good_id，分组的聚合键 */
    @Schema(description = "CSQAQ 平台饰品 good_id，分组的聚合键")
    private Integer goodId;
    /** 饰品显示名称 */
    @Schema(description = "饰品显示名称")
    private String itemName;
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
    /** 二级分类名称 */
    @Schema(description = "二级分类名称")
    private String categoryL2Name;
    /** 该分组关联的全部分类 ID */
    @Schema(description = "该分组关联的全部分类 ID")
    private java.util.List<Long> categoryIds;
    /** 全部分类名称，多个用顿号拼接 */
    @Schema(description = "全部分类名称，多个用顿号拼接")
    private String categoryNames;
    /** 该分组下持有中的饰品件数 */
    @Schema(description = "该分组下持有中的饰品件数")
    private Integer count;
    /** 该分组累计购入总价（元） */
    @Schema(description = "该分组累计购入总价（元）")
    private BigDecimal totalPurchasePrice;
    /** 该分组平均购入单价（元） */
    @Schema(description = "该分组平均购入单价（元）")
    private BigDecimal avgPurchasePrice;
    /** 当前市场参考单价（元） */
    @Schema(description = "当前市场参考单价（元）")
    private BigDecimal currentPrice;
    /** 该分组合计未实现盈亏（元） */
    @Schema(description = "该分组合计未实现盈亏（元）")
    private BigDecimal totalUnrealizedPnl;
    /** 市价最后更新时间 */
    @Schema(description = "市价最后更新时间")
    private LocalDateTime priceUpdatedAt;
    /** 磨损等级（同组饰品通常一致） */
    @Schema(description = "磨损等级（同组饰品通常一致）")
    private String wearLevel;
    /** 该分组下各饰品实例的明细列表 */
    @Schema(description = "该分组下各饰品实例的明细列表")
    private java.util.List<ItemVO> items;
}
