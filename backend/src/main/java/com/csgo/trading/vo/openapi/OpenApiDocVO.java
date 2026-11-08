package com.csgo.trading.vo.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 开放接口文档。
 * <p>
 * {@code GET /api/open/docs} 的响应体。只列出当前开放的接口，并说明令牌头和限流方式。
 * </p>
 */
@Data
@Schema(description = "开放接口文档")
public class OpenApiDocVO {
    /** 调用方携带令牌的请求头名称 */
    @Schema(description = "令牌请求头名称")
    private String headerName;
    /** 鉴权、白名单和限流的统一说明 */
    @Schema(description = "鉴权与限流说明")
    private String authNote;
    /** 当前开放的接口 */
    @Schema(description = "当前开放的接口")
    private List<OpenApiDocItemVO> apis;
}
