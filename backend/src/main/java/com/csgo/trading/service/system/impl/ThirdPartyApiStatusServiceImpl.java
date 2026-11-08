package com.csgo.trading.service.system.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.entity.system.ThirdPartyApiStatus;
import com.csgo.trading.mapper.system.ThirdPartyApiStatusMapper;
import com.csgo.trading.service.system.ThirdPartyApiStatusService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 第三方接口状态持久化。说明最长 500 字，避免监控页被异常堆栈撑开。
 */
@Service
@RequiredArgsConstructor
public class ThirdPartyApiStatusServiceImpl implements ThirdPartyApiStatusService {

    private static final int MESSAGE_LIMIT = 500;
    private final ThirdPartyApiStatusMapper mapper;

    @Override
    public ThirdPartyApiStatus find(String code) {
        if (StrUtil.isBlank(code)) {
            return null;
        }
        return mapper.selectOne(new LambdaQueryWrapper<ThirdPartyApiStatus>()
                .eq(ThirdPartyApiStatus::getCode, code));
    }

    @Override
    public void ensure(String code, String name, String targetUrl) {
        ThirdPartyApiStatus row = find(code);
        LocalDateTime now = LocalDateTime.now();
        if (row == null) {
            row = new ThirdPartyApiStatus();
            row.setCode(code);
            row.setName(name);
            row.setTargetUrl(targetUrl);
            row.setStatus("UNKNOWN");
            row.setEnabled(Boolean.TRUE);
            row.setUpdateTime(now);
            mapper.insert(row);
            return;
        }
        if (StrUtil.equals(row.getName(), name) && StrUtil.equals(row.getTargetUrl(), targetUrl)) {
            return;
        }
        row.setName(name);
        row.setTargetUrl(targetUrl);
        row.setUpdateTime(now);
        mapper.updateById(row);
    }

    @Override
    public void mark(String code, String name, String targetUrl, boolean up, long latencyMs, String message) {
        ThirdPartyApiStatus row = find(code);
        LocalDateTime now = LocalDateTime.now();
        if (row == null) {
            row = new ThirdPartyApiStatus();
            row.setCode(code);
            fill(row, name, targetUrl, up, latencyMs, message, now);
            mapper.insert(row);
            return;
        }
        fill(row, name, targetUrl, up, latencyMs, message, now);
        mapper.updateById(row);
    }

    private void fill(ThirdPartyApiStatus row, String name, String targetUrl, boolean up,
                      long latencyMs, String message, LocalDateTime now) {
        row.setName(name);
        row.setTargetUrl(targetUrl);
        row.setStatus(up ? "UP" : "DOWN");
        row.setLatencyMs(Math.max(0L, latencyMs));
        row.setMessage(StrUtil.sub(StrUtil.blankToDefault(message, ""), 0, MESSAGE_LIMIT));
        row.setCheckedAt(now);
        row.setUpdateTime(now);
        if (row.getEnabled() == null) {
            row.setEnabled(Boolean.TRUE);
        }
    }

    @Override
    public boolean isEnabled(String code) {
        ThirdPartyApiStatus row = find(code);
        if (row == null || row.getEnabled() == null) {
            return true;
        }
        return Boolean.TRUE.equals(row.getEnabled());
    }

    @Override
    public void setEnabled(String code, String name, String targetUrl, boolean enabled) {
        ensure(code, name, targetUrl);
        ThirdPartyApiStatus row = find(code);
        if (row == null) {
            throw new RuntimeException("未知第三方接口");
        }
        row.setEnabled(enabled);
        row.setUpdateTime(LocalDateTime.now());
        mapper.updateById(row);
    }
}
