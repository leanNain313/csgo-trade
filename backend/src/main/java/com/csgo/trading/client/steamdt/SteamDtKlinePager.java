package com.csgo.trading.client.steamdt;

import com.csgo.trading.client.common.BroadMarketClientException;
import com.csgo.trading.config.properties.SteamDtWebProperties;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * SteamDT 大盘 K 线翻页器。
 * <p>
 * 按配置的页大小、间隔和最大页数调用 {@link SteamDtWebClient#fetchBroadKline}，
 * 再用 {@link SteamDtKlinePages} 过滤拼接。供大盘同步在差量、全量和指定日期区间三种场景复用。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SteamDtKlinePager {
    private final SteamDtWebClient steamDtWebClient;
    private final SteamDtWebProperties properties;

    /**
     * 拉取一个周期在时间区间内的全部 K 线。
     * <p>
     * 首页之后每次请求前休眠。被中断时停止翻页并抛出业务异常，避免无间隔空转。
     * </p>
     * @param klineType SteamDT 周期：1 时 K、2 日 K、3 周 K
     * @param startMs 起始毫秒（含），null 表示一直翻到接口没有更多数据
     * @param endMs 结束毫秒（含），null 表示首页不传 maxTime
     * @return 按时间升序、已去重的 K 线
     */
    public List<BroadMarketKlinePointVO> fetch(int klineType, Long startMs, Long endMs) {
        int[] page = {0};
        List<BroadMarketKlinePointVO> points = SteamDtKlinePages.collect(
                startMs, endMs, properties.getKlinePageSize(), properties.getKlineMaxPages(), maxTime -> {
                    if (page[0]++ > 0) {
                        sleep();
                    }
                    return steamDtWebClient.fetchBroadKline(klineType, maxTime).points();
                });
        log.info("SteamDT K 线翻页完成 type={} pages={} rows={} startMs={} endMs={}",
                klineType, page[0], points.size(), startMs, endMs);
        return points;
    }

    private void sleep() {
        int interval = properties.getKlinePageIntervalMs();
        if (interval <= 0) {
            return;
        }
        try {
            Thread.sleep(interval);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BroadMarketClientException("SteamDT K 线翻页被中断", null, "INTERRUPTED", null, e);
        }
    }
}
