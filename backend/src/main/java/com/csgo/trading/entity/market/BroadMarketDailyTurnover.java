package com.csgo.trading.entity.market;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * SteamDT 每日成交额汇总实体，对应表 {@code broad_market_daily_turnover}。
 * <p>
 * 由当日多次统计快照滚动更新，用于成交额折线及概览「昨日」对比。
 * </p>
 */
@Data
@TableName("broad_market_daily_turnover")
public class BroadMarketDailyTurnover {
    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 数据来源，如 STEAMDT_WEB */
    private String source;
    /** 统计业务日（上海时区日历日） */
    private LocalDate statDate;
    /** 当日观测到的最新成交额 */
    private BigDecimal latestTurnover;
    /** 当日首次观测成交额 */
    private BigDecimal firstTurnover;
    /** 成交额增量（最新 - 首次） */
    private BigDecimal turnoverDelta;
    /** 最新成交量 */
    private Long latestTradeNum;
    /** 最新新增量 */
    private Long latestAddNum;
    /** 最新新增估值额 */
    private BigDecimal latestAddValuation;
    /** 当日首次观测时间 */
    private LocalDateTime firstObservedAt;
    /** 当日最近观测时间 */
    private LocalDateTime lastObservedAt;
    /** 当日累计快照次数 */
    private Integer snapshotCount;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 最后更新时间 */
    private LocalDateTime updateTime;
}
