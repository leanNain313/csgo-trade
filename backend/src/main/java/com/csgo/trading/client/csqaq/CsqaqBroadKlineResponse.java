package com.csgo.trading.client.csqaq;

import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/** CSQAQ 大盘 K 线接口返回的原始响应与规范化数据。 */
@Getter
@AllArgsConstructor
public class CsqaqBroadKlineResponse {
    private final int httpStatus;
    private final String rawBody;
    private final List<BroadMarketKlinePointVO> points;
}
