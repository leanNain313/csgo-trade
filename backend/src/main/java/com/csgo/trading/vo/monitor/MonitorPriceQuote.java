package com.csgo.trading.vo.monitor;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 饰品监控与库存共用的一条市价缓存。
 * <p>
 * 按 goodId 存在 Redis Hash {@code cache:monitor:price:{goodId % 10}} 中，
 * 写入后 10 分钟内有效。库存列表和饰品监控列表都读这份结果拼接当前价，不各自维护价格键。
 * </p>
 */
@Data
@Schema(description = "共用市价缓存条目")
public class MonitorPriceQuote {
    /** 悠悠有品出售价，单位元 */
    @Schema(description = "悠悠有品出售价，单位元")
    private BigDecimal price;
    /** 本条价格写入缓存的时间，超过 10 分钟后该条缓存视为失效 */
    @Schema(description = "本条价格写入缓存的时间，超过 10 分钟后该条缓存视为失效")
    private LocalDateTime updatedAt;
}
