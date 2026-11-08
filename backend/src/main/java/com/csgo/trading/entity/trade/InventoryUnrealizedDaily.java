package com.csgo.trading.entity.trade;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.csgo.trading.entity.user.User;

/**
 * 库存未实现盈亏日快照实体，对应数据库表 {@code inventory_unrealized_daily}。
 * <p>
 * 按用户、按自然日汇总持有中（未卖出）饰品的浮动盈亏数据，用于日历热力图、
 * 未实现盈亏趋势分析。定时任务每日收盘时采样并固化当日盈亏极值，
 * 供前端「未实现盈亏日历」功能展示。
 * </p>
 */
@Data
@TableName("inventory_unrealized_daily")
public class InventoryUnrealizedDaily {
    /** 快照主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属用户 ID，关联 {@link User#id} */
    private Long userId;
    /** 统计日期（自然日） */
    private LocalDate statDate;
    /** 当日收盘时的未实现盈亏总额（元） */
    private BigDecimal closingPnl;
    /** 当日内未实现盈亏的最大值（元） */
    private BigDecimal maxPnl;
    /** 当日内未实现盈亏的最小值（元） */
    private BigDecimal minPnl;
    /** 最后一次采样时的未实现盈亏（元） */
    private BigDecimal lastPnl;
    /** 当日采样次数 */
    private Integer sampleCount;
    /** 是否已日结固化：1=是（当日数据不再变更），0=否（仍在采样中） */
    private Integer settled;
    /** 快照记录创建时间 */
    private LocalDateTime createTime;
    /** 快照记录最后更新时间 */
    private LocalDateTime updateTime;
}
