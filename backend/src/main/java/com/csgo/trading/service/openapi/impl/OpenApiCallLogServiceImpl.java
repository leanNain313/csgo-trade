package com.csgo.trading.service.openapi.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.config.properties.OpenApiProperties;
import com.csgo.trading.entity.openapi.OpenApiCallLog;
import com.csgo.trading.mapper.openapi.OpenApiCallLogMapper;
import com.csgo.trading.service.openapi.OpenApiCallLogService;
import com.csgo.trading.vo.openapi.OpenApiCallLogVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 开放平台调用日志实现。
 * <p>
 * 参数按配置截断。失败原因最长 500 字。插入异常被吞掉并打错误日志，调用方已经把响应写回客户端。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OpenApiCallLogServiceImpl implements OpenApiCallLogService {
    private static final int ERROR_MAX = 500;
    private final OpenApiCallLogMapper openApiCallLogMapper;
    private final OpenApiProperties openApiProperties;

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<OpenApiCallLogVO> page(Long current, Long size, Long tokenId, String apiName, String status,
                                             String startDate, String endDate) {
        long pageCurrent = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 10L : Math.min(size, 200L);
        LambdaQueryWrapper<OpenApiCallLog> wrapper = new LambdaQueryWrapper<>();
        if (tokenId != null) {
            wrapper.eq(OpenApiCallLog::getTokenId, tokenId);
        }
        if (StrUtil.isNotBlank(apiName)) {
            wrapper.eq(OpenApiCallLog::getApiName, apiName.trim());
        }
        if (StrUtil.isNotBlank(status)) {
            wrapper.eq(OpenApiCallLog::getStatus, status.trim());
        }
        if (StrUtil.isNotBlank(startDate)) {
            wrapper.ge(OpenApiCallLog::getCreateTime, parseDate(startDate).atStartOfDay());
        }
        if (StrUtil.isNotBlank(endDate)) {
            wrapper.le(OpenApiCallLog::getCreateTime, parseDate(endDate).atTime(LocalTime.MAX));
        }
        wrapper.orderByDesc(OpenApiCallLog::getId);
        Page<OpenApiCallLog> result = openApiCallLogMapper.selectPage(new Page<>(pageCurrent, pageSize), wrapper);
        List<OpenApiCallLogVO> records = result.getRecords().stream()
                .map(item -> BeanUtil.copyProperties(item, OpenApiCallLogVO.class))
                .toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void record(OpenApiCallLog row) {
        if (row == null) {
            return;
        }
        try {
            int paramMax = Math.max(1, openApiProperties.getParamMaxLength());
            row.setParams(StrUtil.sub(row.getParams(), 0, paramMax));
            row.setErrorMsg(StrUtil.sub(row.getErrorMsg(), 0, ERROR_MAX));
            row.setIp(StrUtil.sub(StrUtil.blankToDefault(row.getIp(), "unknown"), 0, 64));
            row.setRoute(StrUtil.sub(StrUtil.blankToDefault(row.getRoute(), "/"), 0, 200));
            row.setApiName(StrUtil.sub(StrUtil.blankToDefault(row.getApiName(), "未知开放接口"), 0, 64));
            row.setTokenName(StrUtil.sub(row.getTokenName(), 0, 64));
            if (row.getCreateTime() == null) {
                row.setCreateTime(LocalDateTime.now());
            }
            openApiCallLogMapper.insert(row);
        } catch (Exception e) {
            log.error("写入开放平台调用日志失败 route={}", row.getRoute(), e);
        }
    }

    /**
     * 解析管理端传入的日期。
     * @param text yyyy-MM-dd
     * @return 日期
     */
    private LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException e) {
            throw new RuntimeException("日期格式应为 yyyy-MM-dd");
        }
    }
}
