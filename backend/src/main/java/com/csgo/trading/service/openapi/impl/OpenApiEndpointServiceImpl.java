package com.csgo.trading.service.openapi.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.config.properties.OpenApiProperties;
import com.csgo.trading.constant.OpenApiCatalog;
import com.csgo.trading.dto.openapi.OpenApiEndpointDocDTO;
import com.csgo.trading.dto.openapi.OpenApiEndpointRateLimitDTO;
import com.csgo.trading.dto.openapi.OpenApiEndpointStatusDTO;
import com.csgo.trading.entity.openapi.OpenApiEndpoint;
import com.csgo.trading.mapper.openapi.OpenApiEndpointMapper;
import com.csgo.trading.service.openapi.OpenApiEndpointService;
import com.csgo.trading.util.OpenApiPath;
import com.csgo.trading.vo.openapi.OpenApiDocItemVO;
import com.csgo.trading.vo.openapi.OpenApiDocVO;
import com.csgo.trading.vo.openapi.OpenApiEndpointVO;
import com.csgo.trading.vo.openapi.OpenApiParamVO;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 开放平台接口目录实现。
 * <p>
 * 启动时按 {@link OpenApiCatalog} 补齐缺失路径，默认开放，限流取 {@code open-api.rate-limit-per-minute}。
 * 读取走内存快照，避免每次外部调用都查库。管理员修改后整表重载，下一笔调用即生效。
 * 参数文档入库前会整理成统一的 JSON 数组。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OpenApiEndpointServiceImpl implements OpenApiEndpointService {
    private static final int RATE_MIN = 1;
    private static final int RATE_MAX = 100000;
    private static final String AUTH_NOTE = "调用开放接口时在请求头携带令牌，头名称见 headerName。"
            + "令牌必须启用；令牌未开启全 IP 开放时，来源 IP 必须在该令牌的白名单中。"
            + "每个接口按令牌单独限流，每分钟额度见该接口的 rateLimitPerMinute，按分钟平滑补充。"
            + "接口关闭后不会出现在本列表，直接调用会返回 403。";
    private final OpenApiEndpointMapper openApiEndpointMapper;
    private final OpenApiProperties openApiProperties;
    private volatile Snapshot snapshot = Snapshot.empty();

    /**
     * 启动时补齐内置接口并装载快照。已有路径的状态、限流和文档保持不变。
     */
    @PostConstruct
    public void init() {
        syncBuiltin();
        reload();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<OpenApiEndpointVO> list() {
        return snapshot.ordered.stream()
                .map(item -> BeanUtil.copyProperties(item, OpenApiEndpointVO.class))
                .toList();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public synchronized void updateStatus(OpenApiEndpointStatusDTO dto) {
        String status = dto.getStatus() == null ? "" : dto.getStatus().trim();
        if (!OpenApiEndpoint.OPEN.equals(status) && !OpenApiEndpoint.CLOSED.equals(status)) {
            throw new RuntimeException("状态只能是开放或关闭");
        }
        OpenApiEndpoint entity = require(dto.getPath());
        entity.setStatus(status);
        entity.setUpdateTime(LocalDateTime.now());
        openApiEndpointMapper.updateById(entity);
        reload();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public synchronized void updateRateLimit(OpenApiEndpointRateLimitDTO dto) {
        Integer rate = dto.getRateLimitPerMinute();
        if (rate == null || rate < RATE_MIN || rate > RATE_MAX) {
            throw new RuntimeException("每分钟限流需在 1 到 100000 之间");
        }
        OpenApiEndpoint entity = require(dto.getPath());
        entity.setRateLimitPerMinute(rate);
        entity.setUpdateTime(LocalDateTime.now());
        openApiEndpointMapper.updateById(entity);
        reload();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public synchronized void updateDoc(OpenApiEndpointDocDTO dto) {
        String name = StrUtil.trim(dto.getName());
        String summary = StrUtil.trim(dto.getSummary());
        if (StrUtil.isBlank(name) || name.length() > 64) {
            throw new RuntimeException("接口名称不能为空且不超过 64 字");
        }
        if (StrUtil.isBlank(summary) || summary.length() > 500) {
            throw new RuntimeException("接口摘要不能为空且不超过 500 字");
        }
        String description = StrUtil.blankToDefault(StrUtil.trim(dto.getDescription()), "");
        String responseDoc = StrUtil.blankToDefault(StrUtil.trim(dto.getResponseDoc()), "");
        if (description.length() > 4000) {
            throw new RuntimeException("接口说明不能超过 4000 字");
        }
        if (responseDoc.length() > 8000) {
            throw new RuntimeException("响应说明不能超过 8000 字");
        }
        OpenApiEndpoint entity = require(dto.getPath());
        entity.setName(name);
        entity.setSummary(summary);
        entity.setDescription(description);
        entity.setParamDoc(normalizeParamDoc(dto.getParamDoc()));
        entity.setResponseDoc(responseDoc);
        entity.setUpdateTime(LocalDateTime.now());
        openApiEndpointMapper.updateById(entity);
        reload();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpenApiEndpoint findByPath(String path) {
        return snapshot.byPath.get(OpenApiPath.normalize(path));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpenApiDocVO publishedDocs() {
        List<OpenApiDocItemVO> apis = new ArrayList<>();
        for (OpenApiEndpoint endpoint : snapshot.ordered) {
            if (OpenApiEndpoint.OPEN.equals(endpoint.getStatus())) {
                apis.add(toDocItem(endpoint));
            }
        }
        OpenApiDocVO vo = new OpenApiDocVO();
        vo.setHeaderName(openApiProperties.getHeaderName());
        vo.setAuthNote(AUTH_NOTE);
        vo.setApis(apis);
        return vo;
    }

    /**
     * 缺少的内置路径插入为开放，限流用配置里的默认值。
     * 已有路径跳过，避免覆盖管理员改过的状态、限流和文档。
     */
    private synchronized void syncBuiltin() {
        int permits = Math.max(RATE_MIN, openApiProperties.getRateLimitPerMinute());
        int inserted = 0;
        for (OpenApiCatalog.Seed seed : OpenApiCatalog.seeds()) {
            String path = OpenApiPath.normalize(seed.getPath());
            Long count = openApiEndpointMapper.selectCount(new LambdaQueryWrapper<OpenApiEndpoint>()
                    .eq(OpenApiEndpoint::getPath, path));
            if (count != null && count > 0) {
                continue;
            }
            OpenApiEndpoint row = new OpenApiEndpoint();
            row.setPath(path);
            row.setHttpMethod(seed.getHttpMethod());
            row.setName(seed.getName());
            row.setSummary(seed.getSummary());
            row.setDescription(seed.getDescription());
            row.setParamDoc(seed.getParamDoc());
            row.setResponseDoc(seed.getResponseDoc());
            row.setStatus(OpenApiEndpoint.OPEN);
            row.setRateLimitPerMinute(permits);
            row.setSortOrder(seed.getSortOrder());
            LocalDateTime now = LocalDateTime.now();
            row.setCreateTime(now);
            row.setUpdateTime(now);
            try {
                openApiEndpointMapper.insert(row);
                inserted++;
            } catch (DuplicateKeyException ex) {
                log.debug("开放接口已存在 path={}", path);
            }
        }
        if (inserted > 0) {
            log.info("开放接口目录补齐 {} 条", inserted);
        }
    }

    /**
     * 整表读入内存。调用方只读这份快照，不改里面的实体。
     */
    private synchronized void reload() {
        List<OpenApiEndpoint> rows = openApiEndpointMapper.selectList(new LambdaQueryWrapper<OpenApiEndpoint>()
                .orderByAsc(OpenApiEndpoint::getSortOrder)
                .orderByAsc(OpenApiEndpoint::getId));
        if (rows == null || rows.isEmpty()) {
            snapshot = Snapshot.empty();
            return;
        }
        Map<String, OpenApiEndpoint> byPath = new LinkedHashMap<>();
        for (OpenApiEndpoint row : rows) {
            byPath.put(row.getPath(), row);
        }
        snapshot = new Snapshot(List.copyOf(rows), Map.copyOf(byPath));
    }

    /**
     * 路径必须已经登记。返回数据库中的新对象，避免直接改内存快照。
     * @param path 请求里的路径
     * @return 持久化实体
     */
    private OpenApiEndpoint require(String path) {
        String key = OpenApiPath.normalize(path);
        OpenApiEndpoint cached = snapshot.byPath.get(key);
        if (cached == null || cached.getId() == null) {
            throw new RuntimeException("接口不存在");
        }
        OpenApiEndpoint fresh = openApiEndpointMapper.selectById(cached.getId());
        if (fresh == null) {
            throw new RuntimeException("接口不存在");
        }
        return fresh;
    }

    /**
     * 把参数文档收成统一 JSON。空白变成空数组。
     * @param raw 管理端提交的原文
     * @return 规范化后的 JSON 数组
     */
    private String normalizeParamDoc(String raw) {
        if (StrUtil.isBlank(raw)) {
            return "[]";
        }
        String text = raw.trim();
        if (!JSONUtil.isTypeJSONArray(text)) {
            throw new RuntimeException("请求参数文档必须是 JSON 数组");
        }
        JSONArray array = JSONUtil.parseArray(text);
        JSONArray normalized = new JSONArray();
        for (int i = 0; i < array.size(); i++) {
            Object rawItem = array.get(i);
            if (!(rawItem instanceof JSONObject item)) {
                throw new RuntimeException("请求参数文档每一项都必须是对象");
            }
            if (StrUtil.isBlank(item.getStr("name"))) {
                throw new RuntimeException("请求参数文档每一项都要填写参数名");
            }
            JSONObject row = new JSONObject(true);
            row.set("name", item.getStr("name").trim());
            row.set("in", StrUtil.blankToDefault(StrUtil.trim(item.getStr("in")), "query"));
            row.set("type", StrUtil.blankToDefault(StrUtil.trim(item.getStr("type")), "string"));
            row.set("required", item.getBool("required", false));
            row.set("description", StrUtil.blankToDefault(item.getStr("description"), ""));
            normalized.add(row);
        }
        String json = normalized.toString();
        if (json.length() > 20000) {
            throw new RuntimeException("请求参数文档过长");
        }
        return json;
    }

    /**
     * 开放文档条目。参数解析失败时给空列表，避免一条脏数据让整个文档接口失败。
     * @param endpoint 开放中的接口
     * @return 文档条目
     */
    private OpenApiDocItemVO toDocItem(OpenApiEndpoint endpoint) {
        OpenApiDocItemVO item = new OpenApiDocItemVO();
        item.setPath(endpoint.getPath());
        item.setHttpMethod(endpoint.getHttpMethod());
        item.setName(endpoint.getName());
        item.setSummary(StrUtil.blankToDefault(endpoint.getSummary(), ""));
        item.setDescription(StrUtil.blankToDefault(endpoint.getDescription(), ""));
        item.setParams(toParams(endpoint.getParamDoc()));
        item.setResponseDoc(StrUtil.blankToDefault(endpoint.getResponseDoc(), ""));
        item.setRateLimitPerMinute(endpoint.getRateLimitPerMinute());
        return item;
    }

    /**
     * 解析参数 JSON。不是数组或缺少名称的项会跳过。
     * @param raw 库存的参数文档
     * @return 参数列表，不为 null
     */
    private List<OpenApiParamVO> toParams(String raw) {
        if (StrUtil.isBlank(raw) || !JSONUtil.isTypeJSONArray(raw)) {
            return List.of();
        }
        JSONArray array = JSONUtil.parseArray(raw);
        List<OpenApiParamVO> params = new ArrayList<>();
        for (int i = 0; i < array.size(); i++) {
            Object rawItem = array.get(i);
            if (!(rawItem instanceof JSONObject item) || StrUtil.isBlank(item.getStr("name"))) {
                continue;
            }
            OpenApiParamVO param = new OpenApiParamVO();
            param.setName(item.getStr("name").trim());
            param.setIn(StrUtil.blankToDefault(item.getStr("in"), "query"));
            param.setType(StrUtil.blankToDefault(item.getStr("type"), "string"));
            param.setRequired(item.getBool("required", false));
            param.setDescription(StrUtil.blankToDefault(item.getStr("description"), ""));
            params.add(param);
        }
        return params;
    }

    /**
     * 接口表的只读快照。一次赋值，读请求不会看到写到一半的列表。
     */
    private static final class Snapshot {
        private final List<OpenApiEndpoint> ordered;
        private final Map<String, OpenApiEndpoint> byPath;

        private Snapshot(List<OpenApiEndpoint> ordered, Map<String, OpenApiEndpoint> byPath) {
            this.ordered = ordered;
            this.byPath = byPath;
        }

        private static Snapshot empty() {
            return new Snapshot(List.of(), Map.of());
        }
    }
}
