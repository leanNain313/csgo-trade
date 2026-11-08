package com.csgo.trading.security;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 单次开放调用的审计上下文，挂在当前请求属性上。
 * <p>
 * 拦截器写入鉴权结果和耗时，响应通知只补充业务 {@code code} 与 {@code message}。
 * 不保存响应体。
 * </p>
 */
@Data
public class OpenApiCallState {
    /** 请求进入拦截器的时间，写入日志 createTime */
    private LocalDateTime requestTime;
    /** 计时起点，纳秒 */
    private long startedAt;
    /** 客户端 IP */
    private String ip;
    /** 应用内路径，不含 context-path 和查询串，与接口表 path 一致 */
    private String route;
    /** 接口名称，来自接口表；未登记时为未知开放接口 */
    private String apiName;
    /** 查询参数 JSON，不含请求头 */
    private String params;
    /** 已识别的令牌 ID，鉴权失败时为空 */
    private Long tokenId;
    /** 令牌名称快照 */
    private String tokenName;
    /** 最终写入日志的 HTTP 状态 */
    private int httpStatus = 200;
    /** SUCCESS 或 FAIL */
    private String callStatus;
    /** 失败原因，成功时为空 */
    private String errorMsg;
    /** 业务响应 code，还没读到 Result 时为空 */
    private Integer businessCode;
    /** 业务响应 message，不含 data */
    private String businessMessage;
    /** 是否已经看到业务 Result */
    private boolean businessSeen;
    /** 是否已经写过调用日志 */
    private boolean logged;
}
