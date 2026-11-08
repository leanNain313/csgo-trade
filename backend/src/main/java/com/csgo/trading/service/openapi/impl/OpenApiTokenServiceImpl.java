package com.csgo.trading.service.openapi.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.HexUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.dto.openapi.OpenApiTokenAllowAllIpDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenCreateDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenStatusDTO;
import com.csgo.trading.entity.openapi.OpenApiToken;
import com.csgo.trading.mapper.openapi.OpenApiTokenMapper;
import com.csgo.trading.service.member.MemberQuotaService;
import com.csgo.trading.service.openapi.OpenApiTokenService;
import com.csgo.trading.vo.openapi.OpenApiTokenCreatedVO;
import com.csgo.trading.vo.openapi.OpenApiTokenVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 开放平台令牌实现。
 * <p>
 * 明文用安全随机数生成 32 字节，摘要使用 Hutool {@link DigestUtil#sha256Hex(String)} 入库。
 * 列表和详情都不回传摘要。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class OpenApiTokenServiceImpl implements OpenApiTokenService {
    private final OpenApiTokenMapper openApiTokenMapper;
    private final MemberQuotaService memberQuotaService;

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<OpenApiTokenVO> pageMine(Long userId, Long current, Long size, String keyword) {
        long pageCurrent = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 10L : Math.min(size, 200L);
        LambdaQueryWrapper<OpenApiToken> wrapper = new LambdaQueryWrapper<OpenApiToken>()
                .eq(OpenApiToken::getUserId, userId)
                .orderByDesc(OpenApiToken::getId);
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.like(OpenApiToken::getName, keyword.trim());
        }
        Page<OpenApiToken> result = openApiTokenMapper.selectPage(new Page<>(pageCurrent, pageSize), wrapper);
        List<OpenApiTokenVO> records = result.getRecords().stream()
                .map(item -> BeanUtil.copyProperties(item, OpenApiTokenVO.class))
                .toList();
        return PageResult.of(records, result.getTotal(), pageCurrent, pageSize);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpenApiTokenCreatedVO createForUser(Long userId, OpenApiTokenCreateDTO dto) {
        memberQuotaService.assertOpenApiAvailable(userId);
        long current = openApiTokenMapper.selectCount(new LambdaQueryWrapper<OpenApiToken>()
                .eq(OpenApiToken::getUserId, userId));
        memberQuotaService.assertApiTokenQuota(userId, current);
        OpenApiToken entity = new OpenApiToken();
        entity.setUserId(userId);
        entity.setName(dto.getName().trim());
        entity.setRemark(StrUtil.trim(dto.getRemark()));
        entity.setStatus(OpenApiToken.ENABLED);
        entity.setAllowAllIp(normalizeAllowAllIp(dto.getAllowAllIp()));
        LocalDateTime now = LocalDateTime.now();
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        String plain = fillSecret(entity);
        openApiTokenMapper.insert(entity);
        return toCreated(entity, plain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateStatusMine(Long userId, Long id, OpenApiTokenStatusDTO dto) {
        OpenApiToken entity = requireOwned(userId, id);
        String status = dto.getStatus() == null ? "" : dto.getStatus().trim();
        if (!OpenApiToken.ENABLED.equals(status) && !OpenApiToken.DISABLED.equals(status)) {
            throw new RuntimeException("状态只能是启用或停用");
        }
        entity.setStatus(status);
        entity.setUpdateTime(LocalDateTime.now());
        openApiTokenMapper.updateById(entity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateAllowAllIpMine(Long userId, Long id, OpenApiTokenAllowAllIpDTO dto) {
        OpenApiToken entity = requireOwned(userId, id);
        entity.setAllowAllIp(normalizeAllowAllIp(dto.getAllowAllIp()));
        entity.setUpdateTime(LocalDateTime.now());
        openApiTokenMapper.updateById(entity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpenApiTokenCreatedVO resetMine(Long userId, Long id) {
        OpenApiToken entity = requireOwned(userId, id);
        String plain = fillSecret(entity);
        entity.setUpdateTime(LocalDateTime.now());
        openApiTokenMapper.updateById(entity);
        return toCreated(entity, plain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpenApiToken requireOwned(Long userId, Long tokenId) {
        OpenApiToken entity = tokenId == null ? null : openApiTokenMapper.selectById(tokenId);
        if (entity == null || userId == null || !userId.equals(entity.getUserId())) {
            throw new RuntimeException("令牌不存在或无权操作");
        }
        return entity;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<OpenApiTokenVO> page(Long current, Long size, String keyword) {
        long pageCurrent = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 10L : Math.min(size, 200L);
        LambdaQueryWrapper<OpenApiToken> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.like(OpenApiToken::getName, keyword.trim());
        }
        wrapper.orderByDesc(OpenApiToken::getId);
        Page<OpenApiToken> result = openApiTokenMapper.selectPage(new Page<>(pageCurrent, pageSize), wrapper);
        List<OpenApiTokenVO> records = result.getRecords().stream()
                .map(item -> BeanUtil.copyProperties(item, OpenApiTokenVO.class))
                .toList();
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpenApiTokenCreatedVO create(OpenApiTokenCreateDTO dto) {
        OpenApiToken entity = new OpenApiToken();
        entity.setName(dto.getName().trim());
        entity.setRemark(StrUtil.trim(dto.getRemark()));
        entity.setStatus(OpenApiToken.ENABLED);
        entity.setAllowAllIp(normalizeAllowAllIp(dto.getAllowAllIp()));
        LocalDateTime now = LocalDateTime.now();
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        String plain = fillSecret(entity);
        openApiTokenMapper.insert(entity);
        return toCreated(entity, plain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateStatus(Long id, OpenApiTokenStatusDTO dto) {
        String status = dto.getStatus() == null ? "" : dto.getStatus().trim();
        if (!OpenApiToken.ENABLED.equals(status) && !OpenApiToken.DISABLED.equals(status)) {
            throw new RuntimeException("状态只能是启用或停用");
        }
        OpenApiToken entity = require(id);
        entity.setStatus(status);
        entity.setUpdateTime(LocalDateTime.now());
        openApiTokenMapper.updateById(entity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateAllowAllIp(Long id, OpenApiTokenAllowAllIpDTO dto) {
        OpenApiToken entity = require(id);
        entity.setAllowAllIp(normalizeAllowAllIp(dto.getAllowAllIp()));
        entity.setUpdateTime(LocalDateTime.now());
        openApiTokenMapper.updateById(entity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpenApiTokenCreatedVO reset(Long id) {
        OpenApiToken entity = require(id);
        String plain = fillSecret(entity);
        entity.setUpdateTime(LocalDateTime.now());
        openApiTokenMapper.updateById(entity);
        return toCreated(entity, plain);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public OpenApiToken findByPlainToken(String plainToken) {
        if (StrUtil.isBlank(plainToken)) {
            return null;
        }
        String hash = DigestUtil.sha256Hex(plainToken.trim());
        return openApiTokenMapper.selectOne(new LambdaQueryWrapper<OpenApiToken>()
                .eq(OpenApiToken::getTokenHash, hash)
                .last("LIMIT 1"));
    }

    /**
     * 写入新的摘要和前缀。
     * @param entity 待更新的令牌
     * @return 明文，调用方负责只返回一次
     */
    private String fillSecret(OpenApiToken entity) {
        byte[] bytes = new byte[32];
        RandomUtil.getSecureRandom().nextBytes(bytes);
        String plain = HexUtil.encodeHexStr(bytes);
        entity.setTokenHash(DigestUtil.sha256Hex(plain));
        entity.setTokenPrefix(plain.substring(0, 8));
        return plain;
    }

    /**
     * 空值按仅白名单处理，只接受 0 和 1。
     * @param allowAllIp 请求中的开关
     * @return 落库值
     */
    private Integer normalizeAllowAllIp(Integer allowAllIp) {
        if (allowAllIp == null) {
            return OpenApiToken.IP_WHITELIST_ONLY;
        }
        if (!OpenApiToken.ALLOW_ALL_IP.equals(allowAllIp) && !OpenApiToken.IP_WHITELIST_ONLY.equals(allowAllIp)) {
            throw new RuntimeException("全 IP 开放只能是 0 或 1");
        }
        return allowAllIp;
    }

    /**
     * 令牌必须存在。
     * @param id 主键
     * @return 实体
     */
    private OpenApiToken require(Long id) {
        OpenApiToken entity = id == null ? null : openApiTokenMapper.selectById(id);
        if (entity == null) {
            throw new RuntimeException("令牌不存在");
        }
        return entity;
    }

    /**
     * 组装带明文的返回，不包含摘要字段。
     * @param entity 已落库的令牌
     * @param plain 明文
     * @return 创建结果
     */
    private OpenApiTokenCreatedVO toCreated(OpenApiToken entity, String plain) {
        OpenApiTokenCreatedVO vo = BeanUtil.copyProperties(entity, OpenApiTokenCreatedVO.class);
        vo.setPlainToken(plain);
        return vo;
    }
}
