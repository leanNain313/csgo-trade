package com.csgo.trading.vo.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 开放文档中的一个接口。
 * <p>
 * 只发给持有令牌的调用方，且只包含当前开放的接口。参数已解析成列表，不再返回 JSON 原文。
 * </p>
 */
@Data
@Schema(description = "开放接口文档条目")
public class OpenApiDocItemVO {
    /** 开放接口唯一路径 */
    @Schema(description = "开放接口唯一路径")
    private String path;
    /** HTTP 方法 */
    @Schema(description = "HTTP 方法")
    private String httpMethod;
    /** 接口名称 */
    @Schema(description = "接口名称")
    private String name;
    /** 一句话说明 */
    @Schema(description = "一句话说明")
    private String summary;
    /** 接口说明 */
    @Schema(description = "接口说明")
    private String description;
    /** 请求参数 */
    @Schema(description = "请求参数")
    private List<OpenApiParamVO> params;
    /** 响应说明 */
    @Schema(description = "响应说明")
    private String responseDoc;
    /** 每个令牌每分钟可调用次数 */
    @Schema(description = "每个令牌每分钟可调用次数")
    private Integer rateLimitPerMinute;
}
