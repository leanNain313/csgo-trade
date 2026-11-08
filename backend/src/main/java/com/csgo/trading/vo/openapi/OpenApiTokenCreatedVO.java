package com.csgo.trading.vo.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 创建或重置令牌后的一次性返回。
 * <p>
 * {@code plainToken} 只出现在这一次响应里。关闭弹窗后管理端无法再查回明文。
 * </p>
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "开放平台令牌明文，仅创建或重置时返回")
public class OpenApiTokenCreatedVO extends OpenApiTokenVO {
    /** 完整明文令牌，仅此一次 */
    @Schema(description = "完整明文令牌，仅此一次")
    private String plainToken;
}
