package com.csgo.trading.entity.trade;

import com.baomidou.mybatisplus.annotation.IdType;

import com.baomidou.mybatisplus.annotation.TableId;

import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

import java.time.LocalDateTime;
import com.csgo.trading.entity.item.ItemCategory;
import com.csgo.trading.entity.item.ItemType;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.entity.user.User;

/**
 * 用户库存饰品实体，对应数据库表 {@code item}。
 * <p>
 * 表示用户实际持有（或曾持有）的 CSGO 饰品实例。每次购入创建一条记录，
 * 卖出后标记为已售（{@link #isSold}=1）但保留历史。通过 {@link #goodId}
 * 关联市场目录 {@link MarketItem}，通过 {@link TransactionRecord} 记录
 * 购入/卖出流水与盈亏计算。
 * </p>
 */

@Data

@TableName("item")

public class Item {

    /** 饰品实例主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属用户 ID，关联 {@link User#id} */
    private Long userId;
    /** 饰品显示名称，通常从市场目录回填 */
    private String itemName;
    /** CSQAQ 平台饰品 ID，关联 {@link MarketItem#goodId} */
    private Integer goodId;
    /** Steam 市场哈希名，全球唯一标识 */
    private String marketHashName;
    /** 旧版饰品类型 ID，关联 {@link ItemType#id}（兼容字段） */
    private Long itemTypeId;
    /** 二级分类 ID，关联 {@link ItemCategory#id} */
    private Long categoryL2Id;
    /** 计数类型，如「普通」「StatTrak」 */
    private String counterType;
    /** 磨损等级，如「崭新出厂」「久经沙场」 */
    private String wearLevel;
    /** 是否已卖出：1=已售，0=持有中 */
    private Integer isSold;
    /** 饰品记录创建时间（即购入时间） */
    private LocalDateTime createTime;
    /** 饰品记录最后更新时间 */
    private LocalDateTime updateTime;
}
