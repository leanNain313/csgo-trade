package com.csgo.trading.mapper.openapi;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.openapi.OpenApiIpWhitelist;

/**
 * 开放平台 IP 白名单数据访问，映射表 {@code open_api_ip_whitelist}。
 * <p>
 * 按令牌与 IP 精确匹配判断是否放行。由白名单管理服务和开放接口拦截器调用。
 * </p>
 */
public interface OpenApiIpWhitelistMapper extends BaseMapper<OpenApiIpWhitelist> {
}
