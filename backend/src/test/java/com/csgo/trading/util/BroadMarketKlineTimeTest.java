package com.csgo.trading.util;

import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BroadMarketKlineTimeTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    @Test
    void collapsesSameDayAndSameHourToPeriodStart() {
        long morning = at(2026, 10, 23, 17, 25, 10);
        long evening = at(2026, 10, 23, 21, 30, 10);
        long yesterdayClose = at(2026, 10, 22, 23, 55, 10);
        List<BroadMarketKlinePointVO> days = BroadMarketKlineTime.collapse("1day", List.of(
                bar(morning, "715.51"),
                bar(evening, "715.33"),
                bar(yesterdayClose, "716.76")
        ));
        assertThat(days).extracting(BroadMarketKlinePointVO::getTime)
                .containsExactly(at(2026, 10, 22, 0, 0, 0), at(2026, 10, 23, 0, 0, 0));
        assertThat(days.get(1).getClose()).isEqualByComparingTo("715.33");

        long hourEarly = at(2026, 10, 23, 21, 10, 10);
        long hourLate = at(2026, 10, 23, 21, 25, 10);
        List<BroadMarketKlinePointVO> hours = BroadMarketKlineTime.collapse("1hour", List.of(
                bar(hourEarly, "715.35"),
                bar(hourLate, "715.34")
        ));
        assertThat(hours).hasSize(1);
        assertThat(hours.get(0).getTime()).isEqualTo(at(2026, 10, 23, 21, 0, 0));
        assertThat(hours.get(0).getClose()).isEqualByComparingTo("715.34");
    }

    @Test
    void alignsClosedWeekToMondayAndKeepsCurrentWeekSeparate() {
        long closed = at(2026, 10, 18, 23, 55, 10);
        long current = at(2026, 10, 23, 17, 25, 10);
        assertThat(BroadMarketKlineTime.align("1week", closed)).isEqualTo(at(2026, 10, 12, 0, 0, 0));
        assertThat(BroadMarketKlineTime.align("1week", current)).isEqualTo(at(2026, 10, 19, 0, 0, 0));
    }

    private static long at(int year, int month, int day, int hour, int minute, int second) {
        return ZonedDateTime.of(year, month, day, hour, minute, second, 0, ZONE).toInstant().toEpochMilli();
    }

    private static BroadMarketKlinePointVO bar(long time, String close) {
        BroadMarketKlinePointVO point = new BroadMarketKlinePointVO();
        point.setTime(time);
        point.setOpen(new BigDecimal("1"));
        point.setClose(new BigDecimal(close));
        point.setHigh(new BigDecimal("1"));
        point.setLow(new BigDecimal("1"));
        return point;
    }
}
