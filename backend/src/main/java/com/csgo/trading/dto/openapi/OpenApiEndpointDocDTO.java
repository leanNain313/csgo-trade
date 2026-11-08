package com.csgo.trading.dto.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 编辑开放接口文档。
 * <p>
 * 路径只用于定位，不能改。参数文档是 JSON 数组，元素包含 name、in、type、required、description。
 * </p>
 */
@Data
@Schema(description = "更新开放接口文档")
public class OpenApiEndpointDocDTO {
    /** 开放接口唯一路径 */
    @Schema(description = "开放接口唯一路径", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "接口路径不能为空")
    @Size(max = 200, message = "接口路径过长")
    private String path;
    /** 接口名称，同时写入之后的调用日志 */
    @Schema(description = "接口名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "接口名称不能为空")
    @Size(max = 64, message = "接口名称不能超过 64 字")
    private String name;
    /** 一句话说明 */
    @Schema(description = "一句话说明", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "接口摘要不能为空")
    @Size(max = 500, message = "接口摘要不能超过 500 字")
    private String summary;
    /** 接口说明，可空 */
    @Schema(description = "接口说明")
    @Size(max = 4000, message = "接口说明不能超过 4000 字")
    private String description;
    /** 请求参数 JSON 数组，可空 */
    @Schema(description = "请求参数文档，JSON 数组")
    @Size(max = 20000, message = "请求参数文档过长")
    private String paramDoc;
    /** 响应说明，可空 */
    @Schema(description = "响应说明")
    @Size(max = 8000, message = "响应说明不能超过 8000 字")
    private String responseDoc;
}
