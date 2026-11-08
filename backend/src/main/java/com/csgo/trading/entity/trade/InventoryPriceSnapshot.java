package com.csgo.trading.entity.trade;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.csgo.trading.entity.user.User;

/**
 * 库存饰品市价采样，对应数据库表 {@code inventory_price_snapshot}。
 * <p>
 * 定时任务按配置周期为每个用户的在库饰品记录一次单价。同一轮采样共用 {@link #batchNo}。
 * 涨跌额相对上一轮快照计算，个人中心用最新一轮里能对比的记录做滚动消息。
 * </p>
 */
@Data
@TableName("inventory_price_snapshot")
public class InventoryPriceSnapshot {
    /** 快照主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 同一轮采样的批次号，同一用户同一时刻的饰品共用 */
    private String batchNo;
    /** 所属用户 ID，关联 {@link User#id} */
    private Long userId;
    /** 目录饰品 ID，同一 goodId 在一轮里只记一条单价 */
    private Integer goodId;
    /** 饰品展示名称 */
    private String itemName;
    /** 本次采样单价，单位元 */
    private BigDecimal price;
    /** 上一轮采样单价，单位元；没有上一轮时为空 */
    private BigDecimal prevPrice;
    /** 涨跌额，等于本次单价减上一轮单价；没有上一轮时为空 */
    private BigDecimal changeAmount;
    /** 涨跌幅百分比，1.25 表示上涨 1.25%；上一轮价格为 0 或缺失时为空 */
    private BigDecimal changeRate;
    /** 本次采样时间，同一批次相同 */
    private LocalDateTime snapshotTime;
    /** 上一轮采样时间 */
    private LocalDateTime prevSnapshotTime;
    /** 采样当时任务配置的周期，单位分钟，默认 60 */
    private Integer intervalMinutes;
    /** 与上一轮快照的实际间隔，单位分钟 */
    private Integer actualMinutes;
    /** 记录写入时间 */
    private LocalDateTime createTime;
}
