package com.csgo.trading.client.probe;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 一次探活的结论。直连策略会顺带回写状态表；入队策略只表示任务已提交。
 */
@Getter
@RequiredArgsConstructor
public class ProbeOutcome {
    /** 接口是否可用。入队尚未执行时为 false，同时 queued 为 true。 */
    private final boolean up;
    /** 是否只是进入队列，结果稍后由消费者回写。 */
    private final boolean queued;
    /** 给人看的短说明 */
    private final String message;

    /**
     * @param message 说明
     * @return 可用
     */
    public static ProbeOutcome up(String message) {
        return new ProbeOutcome(true, false, message);
    }

    /**
     * @param message 失败说明
     * @return 不可用
     */
    public static ProbeOutcome down(String message) {
        return new ProbeOutcome(false, false, message);
    }

    /**
     * @param message 入队说明
     * @return 已入队
     */
    public static ProbeOutcome queued(String message) {
        return new ProbeOutcome(false, true, message);
    }
}
