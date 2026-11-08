package com.csgo.trading.vo.market;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 大盘 K 线分页窗口响应。
 * <p>
 * 每次只返回一段连续 K 线，供前端图表滑动加载。{@code hasMore} 为 true 表示当前最早一根之前仍有历史数据可拉。
 * </p>
 */
@Data
@Schema(description = "大盘 K 线分页窗口响应")
public class BroadMarketKlineWindowVO {
    /** 本窗口 K 线点，按时间升序 */
    private List<BroadMarketKlinePointVO> points = new ArrayList<>();
    /** 是否还能向更早时间翻页（对应图表 forward 加载） */
    @Schema(description = "是否还能向更早时间翻页（对应图表 forward 加载）")
    private boolean hasMore;
}
