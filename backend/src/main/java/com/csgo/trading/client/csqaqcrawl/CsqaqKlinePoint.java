package com.csgo.trading.client.csqaqcrawl;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 爬取服务返回的一根饰品 K 线。时间是毫秒时间戳。
 */
@Data
public class CsqaqKlinePoint {
    /** K 线时间，毫秒 */
    private Long time;
    /** 开盘价 */
    private BigDecimal open;
    /** 收盘价 */
    private BigDecimal close;
    /** 最高价 */
    private BigDecimal high;
    /** 最低价 */
    private BigDecimal low;
    /** 成交量，可空 */
    private Long volume;
    /** 成交额，可空 */
    private BigDecimal turnover;
}
