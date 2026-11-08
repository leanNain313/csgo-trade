package com.csgo.trading.config.thirdparty;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.config.properties.ThirdPartyApiProperties;
import com.csgo.trading.entity.system.ThirdPartyApiStatus;
import com.csgo.trading.mapper.system.ThirdPartyApiStatusMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 启动时把数据库里的探活配置装进 {@link ThirdPartyApiProperties}，不再读取 YAML 清单。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ThirdPartyApiCatalog {

    private final ThirdPartyApiStatusMapper mapper;
    private final ThirdPartyApiProperties properties;

    /**
     * 只加载写了平台类型的行，按展示顺序排列。
     */
    @PostConstruct
    public void load() {
        List<ThirdPartyApiStatus> rows = mapper.selectList(new LambdaQueryWrapper<ThirdPartyApiStatus>()
                .isNotNull(ThirdPartyApiStatus::getType)
                .ne(ThirdPartyApiStatus::getType, "")
                .orderByAsc(ThirdPartyApiStatus::getSortOrder)
                .orderByAsc(ThirdPartyApiStatus::getId));
        List<ThirdPartyApiProperties.Probe> probes = new ArrayList<>();
        for (ThirdPartyApiStatus row : rows) {
            if (row == null || StrUtil.hasBlank(row.getCode(), row.getBaseUrl(), row.getPath())) {
                continue;
            }
            ThirdPartyApiProperties.Probe probe = new ThirdPartyApiProperties.Probe();
            probe.setCode(row.getCode());
            probe.setType(row.getType());
            probe.setTypeName(row.getTypeName());
            probe.setName(row.getName());
            probe.setMode(row.getMode());
            probe.setMethod(row.getHttpMethod());
            probe.setBaseUrl(row.getBaseUrl());
            probe.setPath(row.getPath());
            probe.setQuery(row.getQueryString());
            probe.setBody(row.getBody());
            probes.add(probe);
        }
        properties.setProbes(probes);
        log.info("已从数据库加载第三方探活配置 {} 条", probes.size());
    }
}
