package com.csgo.trading.client.steamdt;

import com.csgo.trading.vo.market.BroadMarketKlinePointVO;

import java.util.List;

/**
 * SteamDT 大盘 K 线单页响应。
 * <p>
 * {@code points} 已按数组下标解析为开收高低量额，时间戳统一为毫秒。顺序保持接口原样，由翻页器再过滤排序。
 * </p>
 * @param httpStatus HTTP 状态码
 * @param body 原始响应正文，供同步日志摘要
 * @param points 本页 K 线，不会为 null
 */
public record SteamDtKlinePage(int httpStatus, String body, List<BroadMarketKlinePointVO> points) {
}
