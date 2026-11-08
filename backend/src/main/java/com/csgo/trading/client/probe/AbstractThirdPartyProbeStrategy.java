package com.csgo.trading.client.probe;

import com.csgo.trading.config.properties.ThirdPartyApiProperties;

/**
 * 第三方接口探活策略。按平台类型复用，同一个类型下的每个接口各探活一次。
 */
public abstract class AbstractThirdPartyProbeStrategy {

    /**
     * 是否处理这条配置。
     * @param probe YAML 中的一条接口
     * @return 匹配时为 true
     */
    public abstract boolean supports(ThirdPartyApiProperties.Probe probe);

    /**
     * 执行一次探活。直连策略自己回写状态；爬取策略只入队。
     * @param probe 要探活的接口
     * @return 本次结论
     */
    public abstract ProbeOutcome execute(ThirdPartyApiProperties.Probe probe);
}
