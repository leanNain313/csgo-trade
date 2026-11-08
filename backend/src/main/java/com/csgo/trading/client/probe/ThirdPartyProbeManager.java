package com.csgo.trading.client.probe;

import cn.hutool.core.util.StrUtil;
import com.csgo.trading.config.properties.CsqaqCrawlProperties;
import com.csgo.trading.config.properties.ThirdPartyApiProperties;
import com.csgo.trading.util.ApiRouteUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 第三方探活策略工厂。按接口配置选择策略，同一平台类型下的多个接口共用一个策略。
 */
@Slf4j
@Component
@DependsOn("thirdPartyApiCatalog")
public class ThirdPartyProbeManager {

    private final List<AbstractThirdPartyProbeStrategy> strategies;
    private final ThirdPartyApiProperties properties;
    private final CsqaqCrawlProperties crawlProperties;

    public ThirdPartyProbeManager(List<AbstractThirdPartyProbeStrategy> strategies,
                                  ThirdPartyApiProperties properties,
                                  CsqaqCrawlProperties crawlProperties) {
        this.strategies = strategies;
        this.properties = properties;
        this.crawlProperties = crawlProperties;
    }

    /**
     * 校验每条接口都有类型、路由，并且恰好有一个策略能处理。
     */
    @PostConstruct
    public void init() {
        if (properties.getProbes() == null || properties.getProbes().isEmpty()) {
            throw new IllegalStateException("数据库未配置第三方接口，请先执行 third_party_api_probe_config.sql");
        }
        Set<String> codes = new HashSet<>();
        for (ThirdPartyApiProperties.Probe probe : properties.getProbes()) {
            validate(probe, codes);
            get(probe);
            log.info("注册第三方接口 {} type={} {}", probe.getCode(), probe.getType(), probe.targetUrl());
        }
    }

    /**
     * 按接口配置选择策略。
     * @param probe 接口配置
     * @return 唯一匹配的策略
     */
    public AbstractThirdPartyProbeStrategy get(ThirdPartyApiProperties.Probe probe) {
        if (probe == null || StrUtil.isBlank(probe.getCode())) {
            throw new IllegalArgumentException("未知第三方接口");
        }
        AbstractThirdPartyProbeStrategy found = null;
        for (AbstractThirdPartyProbeStrategy strategy : strategies) {
            if (!strategy.supports(probe)) {
                continue;
            }
            if (found != null) {
                throw new IllegalStateException("第三方探活策略重复: " + probe.getCode());
            }
            found = strategy;
        }
        if (found == null) {
            throw new IllegalArgumentException("未知第三方接口: " + probe.getCode());
        }
        return found;
    }

    private void validate(ThirdPartyApiProperties.Probe probe, Set<String> codes) {
        if (probe == null || StrUtil.hasBlank(probe.getCode(), probe.getType(), probe.getName(),
                probe.getMode(), probe.getBaseUrl(), probe.getPath())) {
            throw new IllegalStateException("第三方接口配置不完整");
        }
        if (!codes.add(probe.getCode())) {
            throw new IllegalStateException("第三方接口编码重复: " + probe.getCode());
        }
        String method = probe.httpMethod();
        if (!"GET".equals(method) && !"POST".equals(method)) {
            throw new IllegalStateException("第三方接口 " + probe.getCode() + " 的 method 只能是 GET 或 POST");
        }
        if (probe.crawlQueue()) {
            String configured = ApiRouteUtil.join(probe.getBaseUrl(), null, null);
            String actual = ApiRouteUtil.join(crawlProperties.getBaseUrl(), null, null);
            if (!StrUtil.equals(configured, actual)) {
                throw new IllegalStateException("爬取接口 " + probe.getCode() + " 的 base-url 与 csqaq-crawl.base-url 不一致");
            }
        }
    }
}
