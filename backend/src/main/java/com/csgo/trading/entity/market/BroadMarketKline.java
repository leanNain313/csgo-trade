package com.csgo.trading.entity.market;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 大盘 K 线数据点实体，对应表 {@code broad_market_kline}。
 * <p>
 * 按 {@code source + indexId + period + pointTimeMs} 唯一入库。{@code pointTimeMs} 为上海时区周期起点。
 * CSQAQ 使用指数 ID；SteamDT 大盘固定 {@code source=STEAMDT}、{@code indexId=0}。成交额仅 SteamDT 提供。
 * </p>
 */
@Data
@TableName("broad_market_kline")
public class BroadMarketKline {
    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 数据来源标识，如 CSQAQ、STEAMDT */
    private String source;
    /** 指数 ID。SteamDT 大盘固定为 0 */
    private Long indexId;
    /** K 线周期：1hour / 4hour / 1day / 7day / 1week */
    private String period;
    /** K 线点时间（毫秒时间戳） */
    private Long pointTimeMs;
    /** 开盘价 */
    private BigDecimal openPrice;
    /** 收盘价 */
    private BigDecimal closePrice;
    /** 最高价 */
    private BigDecimal highPrice;
    /** 最低价 */
    private BigDecimal lowPrice;
    /** 成交量（若上游提供） */
    private Long volume;
    /** 成交额。SteamDT K 线提供，CSQAQ 为空 */
    private BigDecimal turnover;
    /** 写入本批数据的同步日志 ID */
    private Long syncLogId;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 最后更新时间 */
    private LocalDateTime updateTime;
}
