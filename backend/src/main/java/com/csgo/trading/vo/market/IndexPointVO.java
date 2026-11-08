package com.csgo.trading.vo.market;

import lombok.Data;

import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 大盘指数历史数据点。
 */
@Data
@Schema(description = "大盘指数历史数据点")
public class IndexPointVO {

    /** 时间戳（毫秒） */
    @Schema(description = "时间戳（毫秒）")
    private Long time;

    /** 指数值 */
    @Schema(description = "指数值")
    private BigDecimal index;
}
