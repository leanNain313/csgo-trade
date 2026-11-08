package com.csgo.trading.client.csqaqcrawl;

import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 爬取服务策略工厂。启动时要求枚举每一项都有实现，缺配直接失败。
 */
@Slf4j
@Component
public class CsqaqCrawlApiStrategyManager {

    private final List<AbstractCsqaqCrawlStrategy> strategies;
    private final Map<CsqaqCrawlStrategyEnum, AbstractCsqaqCrawlStrategy> strategyMap =
            new EnumMap<>(CsqaqCrawlStrategyEnum.class);

    public CsqaqCrawlApiStrategyManager(List<AbstractCsqaqCrawlStrategy> strategies) {
        this.strategies = strategies;
    }

    /**
     * 注册策略并校验与枚举一一对应。
     */
    @PostConstruct
    public void init() {
        for (AbstractCsqaqCrawlStrategy strategy : strategies) {
            CsqaqCrawlStrategyEnum type = strategy.supportType();
            if (strategyMap.containsKey(type)) {
                throw new IllegalStateException("爬取服务策略重复注册: " + type);
            }
            strategyMap.put(type, strategy);
            log.info("注册爬取服务策略 {} -> {}", type, type.getBeanName());
        }
        for (CsqaqCrawlStrategyEnum type : CsqaqCrawlStrategyEnum.values()) {
            if (!strategyMap.containsKey(type)) {
                throw new IllegalStateException("缺少爬取服务策略实现: " + type
                        + " beanName=" + type.getBeanName());
            }
        }
    }

    /**
     * 按枚举取策略。
     * @param type 策略枚举
     * @return 策略实现
     */
    public AbstractCsqaqCrawlStrategy getStrategy(CsqaqCrawlStrategyEnum type) {
        AbstractCsqaqCrawlStrategy strategy = strategyMap.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("未找到爬取服务策略: " + type);
        }
        return strategy;
    }
}
