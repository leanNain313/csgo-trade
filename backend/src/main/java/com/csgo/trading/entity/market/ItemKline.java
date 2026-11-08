package com.csgo.trading.entity.market;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 饰品 K 线点。实际落在三张分表之一，表名由 {@link com.csgo.trading.enums.ItemKlineTable} 决定，本类不绑定单表。
 */
@Data
public class ItemKline {
    /** 主键 */
    private Long id;
    /** 数据来源，默认 CSQAQ */
    private String source;
    /** CSQAQ 饰品 good_id，全局唯一 */
    private Integer goodId;
    /** 周期：1hour、4hour、1day、1week */
    private String period;
    /** K 线时间，毫秒 */
    private Long pointTimeMs;
    /** 开盘价 */
    private BigDecimal openPrice;
    /** 收盘价 */
    private BigDecimal closePrice;
    /** 最高价 */
    private BigDecimal highPrice;
    /** 最低价 */
    private BigDecimal lowPrice;
    /** 成交量 */
    private Long volume;
    /** 成交额 */
    private BigDecimal turnover;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
