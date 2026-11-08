package com.csgo.trading.entity.market;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * SteamDT 网页统计接口单次快照实体，对应表 {@code broad_market_stat_snapshot}。
 * <p>
 * 每次成功拉取 summary 写入一条，概览接口取最新一条作为「今日」指标来源。
 * </p>
 */
@Data
@TableName("broad_market_stat_snapshot")
public class BroadMarketStatSnapshot {
    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 数据来源，如 STEAMDT_WEB */
    private String source;
    /** 快照所属业务日 */
    private LocalDate statDate;
    /** 本地观测时间 */
    private LocalDateTime observedAt;
    /** 上游更新时间戳（若有） */
    private Long upstreamUpdateTime;
    /** 大盘指数 */
    private BigDecimal broadMarketIndex;
    /** 相对昨日点数差 */
    private BigDecimal diffYesterday;
    /** 相对昨日涨跌幅 */
    private BigDecimal diffYesterdayRatio;
    /** 今日成交额 */
    private BigDecimal todayTurnover;
    /** 今日成交量 */
    private Long todayTradeNum;
    /** 今日新增量 */
    private Long todayAddNum;
    /** 今日新增估值额 */
    private BigDecimal todayAddValuation;
    /** 今日成交额环比 */
    private BigDecimal todayTradeAmountRatio;
    /** 今日成交量环比 */
    private BigDecimal todayTradeVolumeRatio;
    /** 今日新增量环比 */
    private BigDecimal todayAddNumRatio;
    /** 今日新增额环比 */
    private BigDecimal todayAddAmountRatio;
    /** 存活饰品数量（上游字段） */
    private Long surviveNum;
    /** 持有者数量（上游字段） */
    private Long holdersNum;
    /** 涨跌类型文案 */
    private String riseFallType;
    /** 连续涨跌天数 */
    private Integer riseFallDays;
    /** 表现分（上游字段） */
    private Integer performanceScore;
    /** 关联原始同步日志 ID */
    private Long rawSyncLogId;
    /** 创建时间 */
    private LocalDateTime createTime;
}
