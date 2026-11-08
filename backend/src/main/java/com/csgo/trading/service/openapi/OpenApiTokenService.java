package com.csgo.trading.service.openapi;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.dto.openapi.OpenApiTokenAllowAllIpDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenCreateDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenStatusDTO;
import com.csgo.trading.entity.openapi.OpenApiToken;
import com.csgo.trading.vo.openapi.OpenApiTokenCreatedVO;
import com.csgo.trading.vo.openapi.OpenApiTokenVO;

/**
 * 开放平台令牌管理。
 * <p>
 * 管理员创建、启停和重置令牌。明文只在创建和重置时出现一次，之后只能按摘要校验。
 * </p>
 */
public interface OpenApiTokenService {
    /**
     * 分页查询令牌，可按名称模糊筛选。
     * @param current 页码，从 1 开始
     * @param size 每页条数
     * @param keyword 名称关键字，可空
     * @return 不含明文和摘要的分页结果
     */
    PageResult<OpenApiTokenVO> page(Long current, Long size, String keyword);

    /**
     * 生成新令牌并落库。
     * @param dto 名称与备注
     * @return 含一次性明文的视图
     */
    OpenApiTokenCreatedVO create(OpenApiTokenCreateDTO dto);

    /**
     * 启用或停用令牌。停用后开放接口立即拒绝，白名单记录保留。
     * @param id 令牌 ID
     * @param dto 目标状态
     */
    void updateStatus(Long id, OpenApiTokenStatusDTO dto);

    /**
     * 设置令牌是否对全部 IP 开放。
     * 关闭后恢复白名单校验，已登记的 IP 不会被清掉。
     * @param id 令牌 ID
     * @param dto 1 全 IP 开放，0 仅白名单
     */
    void updateAllowAllIp(Long id, OpenApiTokenAllowAllIpDTO dto);

    /**
     * 作废旧摘要并签发新明文。旧明文立即失效。
     * @param id 令牌 ID
     * @return 含新明文的视图
     */
    OpenApiTokenCreatedVO reset(Long id);

    /**
     * 按请求头里的明文查找令牌。不判断启用状态，由开放平台拦截器决定是否拒绝。
     * @param plainToken 明文令牌
     * @return 令牌；摘要对不上时返回 null
     */
    OpenApiToken findByPlainToken(String plainToken);

    /**
     * 分页查询某个用户名下的令牌，仅会员自助使用。
     * @param userId 用户 ID
     * @param current 页码
     * @param size 每页条数
     * @param keyword 名称关键字，可空
     * @return 该用户的令牌分页
     */
    PageResult<OpenApiTokenVO> pageMine(Long userId, Long current, Long size, String keyword);

    /**
     * 会员自助创建令牌，需先校验会员权益与数量上限。
     * @param userId 用户 ID
     * @param dto 名称与备注
     * @return 含一次性明文的视图
     */
    OpenApiTokenCreatedVO createForUser(Long userId, OpenApiTokenCreateDTO dto);

    /**
     * 会员自助启用或停用令牌。
     * @param userId 用户 ID
     * @param id 令牌 ID
     * @param dto 目标状态
     */
    void updateStatusMine(Long userId, Long id, OpenApiTokenStatusDTO dto);

    /**
     * 会员自助设置是否全 IP 开放。
     * @param userId 用户 ID
     * @param id 令牌 ID
     * @param dto 1 全 IP 开放，0 仅白名单
     */
    void updateAllowAllIpMine(Long userId, Long id, OpenApiTokenAllowAllIpDTO dto);

    /**
     * 会员自助重置令牌明文。
     * @param userId 用户 ID
     * @param id 令牌 ID
     * @return 含新明文的视图
     */
    OpenApiTokenCreatedVO resetMine(Long userId, Long id);

    /**
     * 校验令牌归属某个用户，供会员白名单操作复用。
     * @param userId 用户 ID
     * @param tokenId 令牌 ID
     * @return 令牌实体
     */
    OpenApiToken requireOwned(Long userId, Long tokenId);
}
