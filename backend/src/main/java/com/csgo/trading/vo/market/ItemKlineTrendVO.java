package com.csgo.trading.vo.market;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 监控列表里一根饰品的价格走势，只有日 K 收盘价。
 */
@Data
@Schema(description = "监控列表里一根饰品的价格走势，只有日 K 收盘价")
public class ItemKlineTrendVO {
    /** 饰品 good_id */
    @Schema(description = "饰品 good_id")
    private Integer goodId;
    /** 按时间升序的收盘价 */
    private List<BigDecimal> closes = new ArrayList<>();
}
