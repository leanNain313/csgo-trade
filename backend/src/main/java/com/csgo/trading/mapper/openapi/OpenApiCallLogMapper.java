package com.csgo.trading.mapper.openapi;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.openapi.OpenApiCallLog;

/**
 * 开放平台调用日志数据访问，映射表 {@code open_api_call_log}。
 * <p>
 * 只写入请求侧字段，不映射、不保存接口返回结果。查询由管理端日志服务组装条件。
 * </p>
 */
public interface OpenApiCallLogMapper extends BaseMapper<OpenApiCallLog> {
}
