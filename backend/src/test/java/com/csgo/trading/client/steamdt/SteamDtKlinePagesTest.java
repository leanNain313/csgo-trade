package com.csgo.trading.client.steamdt;

import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class SteamDtKlinePagesTest {
    @Test
    void pagesBackwardAndFiltersByTimestamp() {
        AtomicInteger calls = new AtomicInteger();
        List<BroadMarketKlinePointVO> points = SteamDtKlinePages.collect(1_500_000L, 5_000_000L, 2, 10, maxTime -> {
            calls.incrementAndGet();
            if (maxTime == null) {
                return List.of();
            }
            if (maxTime == 5000L) {
                return List.of(bar(4_000_000L), bar(3_000_000L));
            }
            if (maxTime == 3000L) {
                return List.of(bar(3_000_000L), bar(2_000_000L));
            }
            if (maxTime == 2000L) {
                return List.of(bar(2_000_000L), bar(1_000_000L));
            }
            return List.of();
        });
        assertThat(calls.get()).isEqualTo(3);
        assertThat(points).extracting(BroadMarketKlinePointVO::getTime)
                .containsExactly(2_000_000L, 3_000_000L, 4_000_000L);
    }

    @Test
    void stopsWhenPageRepeatsTimestamps() {
        List<Long> cursors = new ArrayList<>();
        List<BroadMarketKlinePointVO> points = SteamDtKlinePages.collect(null, null, 1, 5, maxTime -> {
            cursors.add(maxTime);
            return List.of(bar(9_000L));
        });
        assertThat(points).hasSize(1);
        assertThat(cursors).containsExactly(null, 9L);
    }

    private BroadMarketKlinePointVO bar(long time) {
        BroadMarketKlinePointVO point = new BroadMarketKlinePointVO();
        point.setTime(time);
        point.setOpen(BigDecimal.ONE);
        point.setClose(BigDecimal.ONE);
        point.setHigh(BigDecimal.ONE);
        point.setLow(BigDecimal.ONE);
        return point;
    }
}
