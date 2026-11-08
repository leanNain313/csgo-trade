package com.csgo.trading.client.csqaq;

/**
 * CSQAQ 队列任务参数键常量，避免业务与策略两侧魔法字符串不一致。
 */
public final class CsqaqTaskParams {
    public static final String HASH_NAMES = "hashNames";
    public static final String USER_ID = "userId";
    public static final String GOOD_ID = "goodId";
    public static final String PERIOD = "period";
    public static final String FULL_SYNC = "fullSync";

    private CsqaqTaskParams() {
    }
}
