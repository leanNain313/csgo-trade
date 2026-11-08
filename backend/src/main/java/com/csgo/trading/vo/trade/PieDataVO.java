package com.csgo.trading.vo.trade;

import lombok.Data;
import java.math.BigDecimal;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 饼图数据项视图对象。
 * <p>
 * 表示统计图表中单个扇区的名称与数值，用于按饰品类型、
 * 品类等维度展示盈亏占比。
 * </p>
 */
@Data
@Schema(description = "饼图数据项视图对象")
public class PieDataVO {
    /** 扇区名称，如饰品类型名「步枪」 */
    @Schema(description = "扇区名称，如饰品类型名「步枪」")
    private String name;
    /** 扇区数值，如该类型的盈亏金额（元） */
    @Schema(description = "扇区数值，如该类型的盈亏金额（元）")
    private BigDecimal value;
}
