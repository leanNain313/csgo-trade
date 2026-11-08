package com.csgo.trading.service.openapi.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.dto.openapi.OpenApiIpWhitelistSaveDTO;
import com.csgo.trading.entity.openapi.OpenApiIpWhitelist;
import com.csgo.trading.entity.openapi.OpenApiToken;
import com.csgo.trading.mapper.openapi.OpenApiIpWhitelistMapper;
import com.csgo.trading.mapper.openapi.OpenApiTokenMapper;
import com.csgo.trading.service.openapi.OpenApiIpWhitelistService;
import com.csgo.trading.service.openapi.OpenApiTokenService;
import com.csgo.trading.util.OpenApiIpResolver;
import com.csgo.trading.vo.openapi.OpenApiIpWhitelistVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 开放平台 IP 白名单实现。
 * <p>
 * 入库前走 {@link OpenApiIpResolver#normalizeRequired}，与拦截器解析客户端 IP 的规则相同。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class OpenApiIpWhitelistServiceImpl implements OpenApiIpWhitelistService {
    private final OpenApiIpWhitelistMapper openApiIpWhitelistMapper;
    private final OpenApiTokenMapper openApiTokenMapper;
    private final OpenApiTokenService openApiTokenService;

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<OpenApiIpWhitelistVO> page(Long current, Long size, Long tokenId) {
        long pageCurrent = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 10L : Math.min(size, 200L);
        LambdaQueryWrapper<OpenApiIpWhitelist> wrapper = new LambdaQueryWrapper<>();
        if (tokenId != null) {
            wrapper.eq(OpenApiIpWhitelist::getTokenId, tokenId);
        }
        wrapper.orderByDesc(OpenApiIpWhitelist::getId);
        Page<OpenApiIpWhitelist> result = openApiIpWhitelistMapper.selectPage(new Page<>(pageCurrent, pageSize), wrapper);
        Map<Long, String> names = tokenNames(result.getRecords());
        List<OpenApiIpWhitelistVO> records = result.getRecords().stream().map(item -> {
            OpenApiIpWhitelistVO vo = new OpenApiIpWhitelistVO();
            vo.setId(item.getId());
            vo.setTokenId(item.getTokenId());
            vo.setTokenName(names.get(item.getTokenId()));
            vo.setIp(item.getIp());
            vo.setRemark(item.getRemark());
            vo.setCreateTime(item.getCreateTime());
            return vo;
        }).toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void create(OpenApiIpWhitelistSaveDTO dto) {
        OpenApiToken token = openApiTokenMapper.selectById(dto.getTokenId());
        if (token == null) {
            throw new RuntimeException("令牌不存在");
        }
        OpenApiIpWhitelist entity = new OpenApiIpWhitelist();
        entity.setTokenId(dto.getTokenId());
        entity.setIp(OpenApiIpResolver.normalizeRequired(dto.getIp()));
        entity.setRemark(StrUtil.trim(dto.getRemark()));
        entity.setCreateTime(LocalDateTime.now());
        try {
            openApiIpWhitelistMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            throw new RuntimeException("该 IP 已在此令牌白名单中");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void delete(Long id) {
        if (id == null || openApiIpWhitelistMapper.deleteById(id) == 0) {
            throw new RuntimeException("白名单记录不存在");
        }
    }

    @Override
    public PageResult<OpenApiIpWhitelistVO> pageMine(Long userId, Long current, Long size, Long tokenId) {
        List<Long> ownedIds = openApiTokenMapper.selectList(new LambdaQueryWrapper<OpenApiToken>()
                        .eq(OpenApiToken::getUserId, userId)
                        .select(OpenApiToken::getId)).stream()
                .map(OpenApiToken::getId)
                .toList();
        if (ownedIds.isEmpty()) {
            return PageResult.of(List.of(), 0L, current == null ? 1L : current, size == null ? 10L : size);
        }
        if (tokenId != null && !ownedIds.contains(tokenId)) {
            throw new RuntimeException("令牌不存在或无权操作");
        }
        long pageCurrent = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 10L : Math.min(size, 200L);
        LambdaQueryWrapper<OpenApiIpWhitelist> wrapper = new LambdaQueryWrapper<OpenApiIpWhitelist>()
                .in(OpenApiIpWhitelist::getTokenId, tokenId == null ? ownedIds : List.of(tokenId))
                .orderByDesc(OpenApiIpWhitelist::getId);
        Page<OpenApiIpWhitelist> result = openApiIpWhitelistMapper.selectPage(new Page<>(pageCurrent, pageSize), wrapper);
        Map<Long, String> names = tokenNames(result.getRecords());
        List<OpenApiIpWhitelistVO> records = result.getRecords().stream().map(item -> {
            OpenApiIpWhitelistVO vo = new OpenApiIpWhitelistVO();
            vo.setId(item.getId());
            vo.setTokenId(item.getTokenId());
            vo.setTokenName(names.get(item.getTokenId()));
            vo.setIp(item.getIp());
            vo.setRemark(item.getRemark());
            vo.setCreateTime(item.getCreateTime());
            return vo;
        }).toList();
        return PageResult.of(records, result.getTotal(), pageCurrent, pageSize);
    }

    @Override
    public void createForUser(Long userId, OpenApiIpWhitelistSaveDTO dto) {
        openApiTokenService.requireOwned(userId, dto.getTokenId());
        create(dto);
    }

    @Override
    public void deleteForUser(Long userId, Long id) {
        OpenApiIpWhitelist row = id == null ? null : openApiIpWhitelistMapper.selectById(id);
        if (row == null) {
            throw new RuntimeException("白名单记录不存在");
        }
        openApiTokenService.requireOwned(userId, row.getTokenId());
        openApiIpWhitelistMapper.deleteById(id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean matches(Long tokenId, String ip) {
        if (tokenId == null || StrUtil.isBlank(ip) || "unknown".equalsIgnoreCase(ip)) {
            return false;
        }
        Long count = openApiIpWhitelistMapper.selectCount(new LambdaQueryWrapper<OpenApiIpWhitelist>()
                .eq(OpenApiIpWhitelist::getTokenId, tokenId)
                .eq(OpenApiIpWhitelist::getIp, ip));
        return count != null && count > 0;
    }

    /**
     * 批量取出本页令牌名称，避免逐行查库。
     * @param rows 当前页白名单
     * @return 令牌 ID 到名称
     */
    private Map<Long, String> tokenNames(List<OpenApiIpWhitelist> rows) {
        List<Long> ids = rows.stream().map(OpenApiIpWhitelist::getTokenId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return openApiTokenMapper.selectList(new LambdaQueryWrapper<OpenApiToken>()
                .in(OpenApiToken::getId, ids)).stream()
                .collect(Collectors.toMap(OpenApiToken::getId, OpenApiToken::getName, (left, right) -> left));
    }
}
