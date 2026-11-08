package com.csgo.trading.vo.trade;

import lombok.Data;

import java.math.BigDecimal;

import java.time.LocalDateTime;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户库存饰品视图对象。
 * <p>
 * 聚合 {@link com.csgo.trading.entity.trade.Item}、购入流水及最新市价信息，
 * 用于库存列表展示。支持树形结构（{@link #children}）表示同 goodId
 * 的多件饰品分组，并计算未实现盈亏。
 * </p>
 */

@Data

@Schema(description = "用户库存饰品视图对象")
public class ItemVO {

    /** 饰品实例 ID */
    @Schema(description = "饰品实例 ID")
    private Long id;
    /** 饰品显示名称 */
    @Schema(description = "饰品显示名称")
    private String itemName;
    /** 旧版饰品类型 ID */
    @Schema(description = "旧版饰品类型 ID")
    private Long itemTypeId;
    /** 饰品类型名称 */
    @Schema(description = "饰品类型名称")
    private String typeName;
    /** 一级分类 ID */
    @Schema(description = "一级分类 ID")
    private Long categoryL1Id;
    /** 二级分类 ID */
    @Schema(description = "二级分类 ID")
    private Long categoryL2Id;
    /** 二级分类名称 */
    @Schema(description = "二级分类名称")
    private String categoryL2Name;
    /** 该饰品关联的全部分类 ID */
    @Schema(description = "该饰品关联的全部分类 ID")
    private List<Long> categoryIds;
    /** 全部分类名称，多个用顿号拼接 */
    @Schema(description = "全部分类名称，多个用顿号拼接")
    private String categoryNames;
    /** CSQAQ 平台饰品 good_id */
    @Schema(description = "CSQAQ 平台饰品 good_id")
    private Integer goodId;
    /** Steam 市场哈希名 */
    @Schema(description = "Steam 市场哈希名")
    private String marketHashName;
    /** 饰品缩略图 URL */
    @Schema(description = "饰品缩略图 URL")
    private String imageUrl;
    /** 计数类型，如「普通」「StatTrak」 */
    @Schema(description = "计数类型，如「普通」「StatTrak」")
    private String counterType;
    /** 磨损等级 */
    @Schema(description = "磨损等级")
    private String wearLevel;
    /** 是否已卖出：1=已售，0=持有中 */
    @Schema(description = "是否已卖出：1=已售，0=持有中")
    private Integer isSold;
    /** 购入价格（元） */
    @Schema(description = "购入价格（元）")
    private BigDecimal purchasePrice;
    /** 购入时间 */
    @Schema(description = "购入时间")
    private LocalDateTime purchaseTime;
    /** 当前市场参考价（元） */
    @Schema(description = "当前市场参考价（元）")
    private BigDecimal currentPrice;
    /** 未实现盈亏（元）= 当前市价 - 购入价 */
    @Schema(description = "未实现盈亏（元）= 当前市价 - 购入价")
    private BigDecimal unrealizedPnl;
    /** 市价最后更新时间 */
    @Schema(description = "市价最后更新时间")
    private LocalDateTime priceUpdatedAt;
    /** 分组内子饰品数量（树形展示时使用） */
    @Schema(description = "分组内子饰品数量（树形展示时使用）")
    private Integer groupCount;
    /** 分组下的子饰品列表（同 goodId 的多件实例） */
    @Schema(description = "分组下的子饰品列表（同 goodId 的多件实例）")
    private List<ItemVO> children;
}
