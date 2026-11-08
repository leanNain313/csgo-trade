package com.csgo.trading.vo.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开放平台调用日志视图。
 * <p>
 * 字段与审计表一致，没有返回结果。详情弹窗也只能看到参数、耗时和失败原因。
 * </p>
 */
@Data
@Schema(description = "开放平台调用日志")
public class OpenApiCallLogVO {
    /** 主键 */
    @Schema(description = "主键")
    private Long id;
    /** 令牌 ID */
    @Schema(description = "令牌 ID")
    private Long tokenId;
    /** 令牌名称快照 */
    @Schema(description = "令牌名称")
    private String tokenName;
    /** 请求 IP */
    @Schema(description = "请求 IP")
    private String ip;
    /** 接口名称 */
    @Schema(description = "接口名称")
    private String apiName;
    /** 请求路径 */
    @Schema(description = "请求路径")
    private String route;
    /** 请求参数 */
    @Schema(description = "请求参数")
    private String params;
    /** HTTP 状态码 */
    @Schema(description = "HTTP 状态码")
    private Integer httpStatus;
    /** SUCCESS 或 FAIL */
    @Schema(description = "SUCCESS 或 FAIL")
    private String status;
    /** 失败原因 */
    @Schema(description = "失败原因")
    private String errorMsg;
    /** 响应耗时，毫秒 */
    @Schema(description = "响应耗时，毫秒")
    private Long costMs;
    /** 请求时间 */
    @Schema(description = "请求时间")
    private LocalDateTime createTime;
}
