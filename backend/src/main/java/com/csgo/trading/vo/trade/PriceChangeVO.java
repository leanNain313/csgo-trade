package com.csgo.trading.vo.trade;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 个人中心饰品涨跌消息。
 * <p>
 * 一条记录对应某个在库饰品相对上一轮采样的单价变化。前端按列表自动滚动展示，
 * 对比文案由服务端根据任务周期和实际间隔生成。
 * </p>
 */
@Data
@Schema(description = "饰品涨跌消息")
public class PriceChangeVO {
    /** 目录饰品 ID */
    @Schema(description = "目录饰品 ID")
    private Integer goodId;
    /** 饰品名称 */
    @Schema(description = "饰品名称")
    private String itemName;
    /** 本轮单价，单位元 */
    @Schema(description = "本轮单价，单位元")
    private BigDecimal price;
    /** 上一轮单价，单位元 */
    @Schema(description = "上一轮单价，单位元")
    private BigDecimal prevPrice;
    /** 涨跌额，单位元，正数为涨 */
    @Schema(description = "涨跌额，单位元，正数为涨")
    private BigDecimal changeAmount;
    /** 涨跌幅百分比，正数为涨；上一轮价格为 0 时为空 */
    @Schema(description = "涨跌幅百分比，正数为涨")
    private BigDecimal changeRate;
    /** 本轮采样时间 */
    @Schema(description = "本轮采样时间")
    private LocalDateTime snapshotTime;
    /** 上一轮采样时间 */
    @Schema(description = "上一轮采样时间")
    private LocalDateTime prevSnapshotTime;
    /** 与上一轮的实际间隔，单位分钟 */
    @Schema(description = "与上一轮的实际间隔，单位分钟")
    private Integer actualMinutes;
    /** 滚动消息上使用的对比说明，如「上一小时」或「上次采样（12分钟前）」 */
    @Schema(description = "对比说明")
    private String compareText;
}
