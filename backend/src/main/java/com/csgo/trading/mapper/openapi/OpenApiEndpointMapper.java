package com.csgo.trading.mapper.openapi;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.openapi.OpenApiEndpoint;

/**
 * 开放平台接口数据访问，映射表 {@code open_api_endpoint}。
 * <p>
 * 继承 {@link BaseMapper} 做标准 CRUD。按路径查找和目录补齐在 Service 中完成，
 * 供 {@link com.csgo.trading.service.openapi.impl.OpenApiEndpointServiceImpl} 与开放接口拦截器使用。
 * </p>
 */
public interface OpenApiEndpointMapper extends BaseMapper<OpenApiEndpoint> {
}
