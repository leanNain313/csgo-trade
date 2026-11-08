package com.csgo.trading.client.csqaqcrawl;

import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;

import java.util.Map;

/**
 * 爬取服务队列策略。
 * 消费者在漏桶放行后调用 {@link #execute(Map)}。实现类的 {@code @Component} 名必须与枚举 beanName 一致。
 */
public abstract class AbstractCsqaqCrawlStrategy {

    /**
     * @return 本策略对应的枚举
     */
    public abstract CsqaqCrawlStrategyEnum supportType();

    /**
     * 执行爬取服务调用。
     * @param params 入队参数
     */
    public abstract void execute(Map<String, Object> params);
}
