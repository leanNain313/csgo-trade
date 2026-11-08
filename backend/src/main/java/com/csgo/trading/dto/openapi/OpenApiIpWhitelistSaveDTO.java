package com.csgo.trading.dto.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 为某个令牌新增一条 IP 白名单。
 * <p>
 * IP 会按开放接口拦截器同一套规则规范化后再入库，保证登记值和调用时解析值一致。
 * </p>
 */
@Data
@Schema(description = "新增开放平台 IP 白名单")
public class OpenApiIpWhitelistSaveDTO {
    /** 令牌 ID */
    @Schema(description = "令牌 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择令牌")
    private Long tokenId;
    /** 允许调用的 IP */
    @Schema(description = "客户端 IP", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "IP 不能为空")
    @Size(max = 64, message = "IP 不能超过 64 个字符")
    private String ip;
    /** 备注，可空 */
    @Schema(description = "备注")
    @Size(max = 200, message = "备注不能超过 200 个字符")
    private String remark;
}
