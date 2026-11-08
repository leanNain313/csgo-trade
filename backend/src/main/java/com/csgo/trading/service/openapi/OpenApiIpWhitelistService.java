package com.csgo.trading.service.openapi;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.dto.openapi.OpenApiIpWhitelistSaveDTO;
import com.csgo.trading.vo.openapi.OpenApiIpWhitelistVO;

/**
 * 开放平台按令牌维护 IP 白名单。
 * <p>
 * 调用侧只认这里登记过的 IP。未开启全 IP 开放、且某个令牌一条记录都没有时，拦截器拒绝该令牌的全部请求。
 * </p>
 */
public interface OpenApiIpWhitelistService {
    /**
     * 分页查询白名单，可限定某个令牌。
     * @param current 页码，从 1 开始
     * @param size 每页条数
     * @param tokenId 令牌 ID，可空表示全部
     * @return 带令牌名称的分页结果
     */
    PageResult<OpenApiIpWhitelistVO> page(Long current, Long size, Long tokenId);

    /**
     * 为令牌新增一个 IP。同一令牌下 IP 不可重复。
     * @param dto 令牌、IP 与备注
     */
    void create(OpenApiIpWhitelistSaveDTO dto);

    /**
     * 删除一条白名单。
     * @param id 白名单主键
     */
    void delete(Long id);

    /**
     * 判断该令牌是否允许这个 IP。没有任何白名单记录时返回 false。
     * @param tokenId 令牌 ID
     * @param ip 已规范化的客户端 IP
     * @return 允许调用时为 true
     */
    boolean matches(Long tokenId, String ip);

    /**
     * 分页查询某个用户名下全部令牌的白名单。
     * @param userId 用户 ID
     * @param current 页码
     * @param size 每页条数
     * @param tokenId 令牌 ID，可空
     * @return 白名单分页
     */
    PageResult<OpenApiIpWhitelistVO> pageMine(Long userId, Long current, Long size, Long tokenId);

    /**
     * 为当前用户自己的令牌新增 IP。
     * @param userId 用户 ID
     * @param dto 令牌、IP 与备注
     */
    void createForUser(Long userId, OpenApiIpWhitelistSaveDTO dto);

    /**
     * 删除当前用户名下令牌的白名单记录。
     * @param userId 用户 ID
     * @param id 白名单主键
     */
    void deleteForUser(Long userId, Long id);
}
