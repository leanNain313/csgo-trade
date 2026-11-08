package com.csgo.trading.service.openapi;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.entity.openapi.OpenApiCallLog;
import com.csgo.trading.vo.openapi.OpenApiCallLogVO;

/**
 * 开放平台调用日志。
 * <p>
 * 写入由开放平台拦截器在请求结束时触发，查询给管理员审计页使用。日志实体本身没有返回结果字段。
 * </p>
 */
public interface OpenApiCallLogService {
    /**
     * 按令牌、接口名称、状态和日期分页查询。
     * @param current 页码，从 1 开始
     * @param size 每页条数
     * @param tokenId 令牌 ID，可空
     * @param apiName 接口名称，可空，精确匹配
     * @param status SUCCESS 或 FAIL，可空
     * @param startDate 起始日 yyyy-MM-dd，可空，含当天
     * @param endDate 结束日 yyyy-MM-dd，可空，含当天
     * @return 调用日志分页
     */
    PageResult<OpenApiCallLogVO> page(Long current, Long size, Long tokenId, String apiName, String status,
                                      String startDate, String endDate);

    /**
     * 写入一条调用日志。数据库失败只记录错误，不向外抛，避免把已成功的开放接口改成失败。
     * @param log 已填好的日志，方法内会截断参数和失败原因
     */
    void record(OpenApiCallLog log);
}
