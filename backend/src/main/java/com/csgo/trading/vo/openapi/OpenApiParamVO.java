package com.csgo.trading.vo.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 开放接口的一个请求参数说明。
 * <p>
 * 由接口表里的参数 JSON 解析而来，只出现在开放文档响应中。
 * </p>
 */
@Data
@Schema(description = "开放接口请求参数")
public class OpenApiParamVO {
    /** 参数名 */
    @Schema(description = "参数名")
    private String name;
    /** 参数位置，目前为 query */
    @Schema(description = "参数位置，如 query")
    private String in;
    /** 参数类型，如 string、integer */
    @Schema(description = "参数类型")
    private String type;
    /** 是否必填 */
    @Schema(description = "是否必填")
    private Boolean required;
    /** 参数说明 */
    @Schema(description = "参数说明")
    private String description;
}
