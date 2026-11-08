package com.csgo.trading.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JobCronIntervalTest {
    @Test
    void parsesCommonCronSteps() {
        assertThat(JobCronInterval.minutes(null)).isEqualTo(60);
        assertThat(JobCronInterval.minutes("0 0 * * * ?")).isEqualTo(60);
        assertThat(JobCronInterval.minutes("0 0/30 * * * ?")).isEqualTo(30);
        assertThat(JobCronInterval.minutes("0 */15 * * * ?")).isEqualTo(15);
        assertThat(JobCronInterval.minutes("0 5/30 * * * ?")).isEqualTo(30);
        assertThat(JobCronInterval.minutes("0 0 0/2 * * ?")).isEqualTo(120);
        assertThat(JobCronInterval.minutes("not-a-cron")).isEqualTo(60);
    }

    @Test
    void labelsMatchDesignedIntervalUnlessActualGapDiffers() {
        assertThat(JobCronInterval.compareLabel(60)).isEqualTo("上一小时");
        assertThat(JobCronInterval.compareLabel(120)).isEqualTo("上2小时");
        assertThat(JobCronInterval.compareLabel(30)).isEqualTo("上30分钟");
        assertThat(JobCronInterval.lineLabel(60, 58)).isEqualTo("上一小时");
        assertThat(JobCronInterval.lineLabel(60, 2)).isEqualTo("上次采样（2分钟前）");
        assertThat(JobCronInterval.lineLabel(60, null)).isEqualTo("上一小时");
    }
}
