package com.csgo.trading.entity.item;

import com.baomidou.mybatisplus.annotation.IdType;

import com.baomidou.mybatisplus.annotation.TableId;

import com.baomidou.mybatisplus.annotation.TableName;

import lombok.Data;

import java.time.LocalDateTime;
import com.csgo.trading.entity.trade.Item;

/**
 * 市场饰品目录实体，对应数据库表 {@code market_item}。
 * <p>
 * 存储从 CSQAQ 等第三方平台同步的 CSGO 饰品标准目录信息，作为购入时的
 * 饰品检索、分类绑定与价格参考的数据源。与用户库存 {@link Item} 不同，
 * 本实体描述的是「市场上有哪些饰品」，而非「用户拥有哪些饰品」。
 * </p>
 */

@Data

@TableName("market_item")

public class MarketItem {

    /** 系统内部目录 ID（本系统主键，自增） */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** CSQAQ 第三方平台饰品 good_id，用于跨平台标识同一饰品 */
    private Integer goodId;
    /** 饰品中文显示名称，如「AK-47 | 二西莫夫 (久经沙场)」 */
    private String name;
    /** Steam 市场哈希名（market_hash_name），全球唯一标识符 */
    private String marketHashName;
    /** 饰品缩略图 URL */
    private String imageUrl;
    /** 一级分类 ID，关联 {@link ItemCategory#id}（level=1） */
    private Long categoryL1Id;
    /** 二级分类 ID，关联 {@link ItemCategory#id}（level=2） */
    private Long categoryL2Id;
    /** 磨损等级，如「崭新出厂」「久经沙场」等 */
    private String wearLevel;
    /** 是否为 StatTrak 计数版：1=是，0=否 */
    private Integer isStattrak;
    /** 是否为纪念品（Souvenir）：1=是，0=否 */
    private Integer isSouvenir;
    /** 目录条目状态：1=有效，0=已下架或禁用 */
    private Integer status;
    /** 目录条目创建时间 */
    private LocalDateTime createTime;
    /** 目录条目最后更新时间（如同步刷新） */
    private LocalDateTime updateTime;
}
