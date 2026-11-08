package com.csgo.trading.enums;

/**
 * 本地爬取服务队列策略。
 * <p>
 * 当前登记健康检查，以及饰品 K 线的全量、差量同步。
 * 新增可入队接口时：实现 {@link com.csgo.trading.client.csqaqcrawl.AbstractCsqaqCrawlStrategy}，
 * 并在此追加一项，beanName 与 {@code @Component} 名称一致。
 * </p>
 */
public enum CsqaqCrawlStrategyEnum {
    /** 调用爬取服务健康检查并回写监控状态 */
    CRAWL_HEALTH(BeanNames.CRAWL_HEALTH, "爬取服务健康检查"),
    /** 饰品 K 线全量，按 goodId 与周期入队 */
    KLINE_FULL(BeanNames.KLINE_FULL, "饰品K线全量"),
    /** 饰品 K 线差量，按 goodId 与周期入队 */
    KLINE_DELTA(BeanNames.KLINE_DELTA, "饰品K线差量");

    private final String beanName;
    private final String description;

    CsqaqCrawlStrategyEnum(String beanName, String description) {
        this.beanName = beanName;
        this.description = description;
    }

    /**
     * @return Spring 容器中的策略 Bean 名
     */
    public String getBeanName() {
        return beanName;
    }

    /**
     * @return 任务中心展示名称
     */
    public String getDescription() {
        return description;
    }

    /**
     * 策略 Bean 名常量，供 {@code @Component} 引用。
     */
    public static final class BeanNames {
        public static final String CRAWL_HEALTH = "csqaqCrawlHealthStrategy";
        public static final String KLINE_FULL = "csqaqCrawlKlineFullStrategy";
        public static final String KLINE_DELTA = "csqaqCrawlKlineDeltaStrategy";

        private BeanNames() {
        }
    }
}
