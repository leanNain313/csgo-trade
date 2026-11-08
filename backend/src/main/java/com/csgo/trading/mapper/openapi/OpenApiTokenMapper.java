package com.csgo.trading.mapper.openapi;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.openapi.OpenApiToken;

/**
 * 开放平台令牌数据访问，映射表 {@code open_api_token}。
 * <p>
 * 继承 {@link BaseMapper} 做标准 CRUD。按摘要查找在 Service 里用条件构造器完成，
 * 供 {@link com.csgo.trading.service.openapi.impl.OpenApiTokenServiceImpl} 与开放平台拦截器使用。
 * </p>
 */
public interface OpenApiTokenMapper extends BaseMapper<OpenApiToken> {
}
