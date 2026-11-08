package com.csgo.trading.client.csqaq;

import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * CSQAQ 策略工厂/管理器：按枚举解析策略 Bean。
 * 启动时校验枚举每一项均有对应实现，缺配则 fail-fast。
 */
@Slf4j
@Component
public class CsqaqApiStrategyManager {

    private final List<AbstractCsqaqApiStrategy> strategies;
    private final Map<CsqaqApiStrategyEnum, AbstractCsqaqApiStrategy> strategyMap =
            new EnumMap<>(CsqaqApiStrategyEnum.class);

    public CsqaqApiStrategyManager(List<AbstractCsqaqApiStrategy> strategies) {
        this.strategies = strategies;
    }

    /**
     * 收集全部策略并校验与枚举一一对应。
     */
    @PostConstruct
    public void init() {
        for (AbstractCsqaqApiStrategy strategy : strategies) {
            CsqaqApiStrategyEnum type = strategy.supportType();
            if (strategyMap.containsKey(type)) {
                throw new IllegalStateException("CSQAQ 策略重复注册: " + type);
            }
            String expectedBean = type.getBeanName();
            String actualBean = strategy.supportType().getBeanName();
            if (!expectedBean.equals(actualBean)) {
                throw new IllegalStateException("CSQAQ 策略 beanName 不一致: " + type);
            }
            strategyMap.put(type, strategy);
            log.info("注册 CSQAQ 策略 {} -> {}", type, expectedBean);
        }
        for (CsqaqApiStrategyEnum type : CsqaqApiStrategyEnum.values()) {
            if (!strategyMap.containsKey(type)) {
                throw new IllegalStateException("缺少 CSQAQ 策略实现: " + type
                        + " beanName=" + type.getBeanName());
            }
        }
    }

    /**
     * 按枚举获取策略实例。
     * @param type 策略枚举
     * @return 策略实现
     */
    public AbstractCsqaqApiStrategy getStrategy(CsqaqApiStrategyEnum type) {
        AbstractCsqaqApiStrategy strategy = strategyMap.get(type);
        if (strategy == null) {
            throw new IllegalArgumentException("未找到 CSQAQ 策略: " + type);
        }
        return strategy;
    }
}
