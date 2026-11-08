package com.csgo.trading.client.csqaq;

import com.csgo.trading.enums.CsqaqApiStrategyEnum;

import java.util.Map;

/**
 * CSQAQ 第三方接口策略抽象类。
 * <p>
 * 每个外部 HTTP 接口对应一个实现类，由消费者在漏桶放行后调用 {@link #execute(Map)}。
 * 实现类须用 {@code @Component(枚举.beanName)} 注册，并与 {@link CsqaqApiStrategyEnum} 一致。
 * </p>
 */
public abstract class AbstractCsqaqApiStrategy {

    /**
     * 本策略对应的枚举（含容器名）。
     * @return 策略枚举
     */
    public abstract CsqaqApiStrategyEnum supportType();

    /**
     * 执行第三方调用与结果回写。
     * @param params 生产者投递的参数
     */
    public abstract void execute(Map<String, Object> params);
}
