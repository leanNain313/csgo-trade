package com.csgo.trading.vo.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开放平台接口管理视图。
 * <p>
 * 给管理员列表和编辑回填使用，包含开放状态、限流和文档原文。不含内部实现细节。
 * </p>
 */
@Data
@Schema(description = "开放平台接口")
public class OpenApiEndpointVO {
    /** 主键，仅管理端表格使用 */
    @Schema(description = "主键")
    private Long id;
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
    /** 请求参数文档 JSON 数组原文 */
    @Schema(description = "请求参数文档 JSON")
    private String paramDoc;
    /** 响应说明 */
    @Schema(description = "响应说明")
    private String responseDoc;
    /** OPEN 或 CLOSED */
    @Schema(description = "OPEN 开放 / CLOSED 关闭")
    private String status;
    /** 每个令牌每分钟可调用次数 */
    @Schema(description = "每个令牌每分钟可调用次数")
    private Integer rateLimitPerMinute;
    /** 排序 */
    @Schema(description = "排序，小的在前")
    private Integer sortOrder;
    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    /** 更新时间 */
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
