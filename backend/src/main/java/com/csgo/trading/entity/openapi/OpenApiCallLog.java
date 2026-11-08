package com.csgo.trading.entity.openapi;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开放平台调用日志，对应表 {@code open_api_call_log}。
 * <p>
 * 记录请求 IP、接口名称、路由、请求参数和响应耗时。故意不包含返回结果列，
 * 失败时只留短的 {@code errorMsg}，避免把 K 线或目录数据写入审计表。
 * </p>
 */
@Data
@TableName("open_api_call_log")
public class OpenApiCallLog {
    /** 调用成功 */
    public static final String SUCCESS = "SUCCESS";
    /** 调用失败，含鉴权、白名单、限流和业务拒绝 */
    public static final String FAIL = "FAIL";
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 令牌 ID，未通过鉴权时为空 */
    private Long tokenId;
    /** 请求当时的令牌名称快照 */
    private String tokenName;
    /** 客户端 IP */
    private String ip;
    /** 接口名称，如「查询大盘 K 线」 */
    private String apiName;
    /** 请求路径 */
    private String route;
    /** 查询参数 JSON，不含请求头 */
    private String params;
    /** Servlet HTTP 状态码 */
    private Integer httpStatus;
    /** {@link #SUCCESS} 或 {@link #FAIL} */
    private String status;
    /** 失败原因短文案，成功时为空 */
    private String errorMsg;
    /** 从进入拦截器到写完响应的耗时，毫秒 */
    private Long costMs;
    /** 请求进入时间 */
    private LocalDateTime createTime;
}
