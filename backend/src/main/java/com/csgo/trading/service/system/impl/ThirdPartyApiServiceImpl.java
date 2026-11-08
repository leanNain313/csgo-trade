package com.csgo.trading.service.system.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.csgo.trading.client.probe.AbstractThirdPartyProbeStrategy;
import com.csgo.trading.client.probe.ProbeOutcome;
import com.csgo.trading.client.probe.ThirdPartyProbeManager;
import com.csgo.trading.config.properties.ThirdPartyApiProperties;
import com.csgo.trading.entity.system.ThirdPartyApiStatus;
import com.csgo.trading.service.system.SysJobTaskService;
import com.csgo.trading.service.system.ThirdPartyApiService;
import com.csgo.trading.service.system.ThirdPartyApiStatusService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.system.ThirdPartyApiStatusVO;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 第三方接口监控编排。直连探活走独立单线程，避免占用定时任务线程池；爬取探活只入队。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThirdPartyApiServiceImpl implements ThirdPartyApiService {

    private final ThirdPartyApiProperties properties;
    private final ThirdPartyProbeManager probeManager;
    private final ThirdPartyApiStatusService statusService;
    private final SysJobTaskService sysJobTaskService;
    private final ExecutorService probeExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "third-party-probe");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * 关闭手动探活线程。
     */
    @PreDestroy
    public void shutdown() {
        probeExecutor.shutdownNow();
    }

    @Override
    public List<ThirdPartyApiStatusVO> list() {
        List<ThirdPartyApiStatusVO> result = new ArrayList<>();
        for (ThirdPartyApiProperties.Probe probe : properties.getProbes()) {
            String url = displayUrl(probe);
            statusService.ensure(probe.getCode(), probe.getName(), url);
            ThirdPartyApiStatus row = statusService.find(probe.getCode());
            ThirdPartyApiStatusVO vo = new ThirdPartyApiStatusVO();
            if (row != null) {
                BeanUtil.copyProperties(row, vo);
            } else {
                vo.setCode(probe.getCode());
                vo.setName(probe.getName());
                vo.setTargetUrl(url);
                vo.setStatus("UNKNOWN");
            }
            vo.setType(probe.getType());
            vo.setTypeName(StrUtil.blankToDefault(probe.getTypeName(), probe.getType()));
            vo.setName(probe.getName());
            vo.setTargetUrl(url);
            if (vo.getEnabled() == null) {
                vo.setEnabled(Boolean.TRUE);
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    public void submitTest(String code) {
        ThirdPartyApiProperties.Probe probe = properties.find(code);
        if (probe == null) {
            throw new RuntimeException("未知第三方接口");
        }
        if (!statusService.isEnabled(code)) {
            throw new RuntimeException("该接口探活已关闭");
        }
        AbstractThirdPartyProbeStrategy strategy = probeManager.get(probe);
        if (probe.crawlQueue()) {
            ProbeOutcome outcome = strategy.execute(probe);
            if (!outcome.isQueued()) {
                throw new RuntimeException(StrUtil.blankToDefault(outcome.getMessage(), "探活未入队"));
            }
            return;
        }
        String creator = StrUtil.blankToDefault(UserContext.getUsername(), "admin");
        Map<String, Object> params = new HashMap<>();
        params.put("code", code);
        Long taskId = sysJobTaskService.create("PROBE", "探活-" + probe.getName(), code, params,
                "手动探活第三方接口", "PROBE", IdUtil.fastSimpleUUID(), creator);
        probeExecutor.execute(() -> runDirect(taskId, strategy, probe));
    }

    @Override
    public void setEnabled(String code, boolean enabled) {
        ThirdPartyApiProperties.Probe probe = properties.find(code);
        if (probe == null) {
            throw new RuntimeException("未知第三方接口");
        }
        statusService.setEnabled(code, probe.getName(), displayUrl(probe), enabled);
    }

    @Override
    public String probeScheduled() {
        List<String> parts = new ArrayList<>();
        for (ThirdPartyApiProperties.Probe probe : properties.getProbes()) {
            if (!statusService.isEnabled(probe.getCode())) {
                parts.add(probe.getName() + " 已关闭");
                continue;
            }
            try {
                ProbeOutcome outcome = probeManager.get(probe).execute(probe);
                parts.add(probe.getName() + " " + outcome.getMessage());
            } catch (Exception e) {
                parts.add(probe.getName() + " 探活异常");
                log.warn("定时探活失败 code={}: {}", probe.getCode(), e.getMessage());
            }
        }
        return String.join("；", parts);
    }

    private void runDirect(Long taskId, AbstractThirdPartyProbeStrategy strategy,
                           ThirdPartyApiProperties.Probe probe) {
        long start = System.currentTimeMillis();
        try {
            sysJobTaskService.markRunning(taskId);
            ProbeOutcome outcome = strategy.execute(probe);
            long costMs = System.currentTimeMillis() - start;
            sysJobTaskService.markFinish(taskId, outcome.isUp(), costMs, outcome.isUp() ? null : outcome.getMessage());
        } catch (Exception e) {
            try {
                sysJobTaskService.markFinish(taskId, false, System.currentTimeMillis() - start, e.getMessage());
            } catch (Exception ex) {
                log.warn("任务中心状态更新失败 id={}: {}", taskId, ex.getMessage());
            }
        }
    }

    private String displayUrl(ThirdPartyApiProperties.Probe probe) {
        return probe.targetUrl();
    }
}
