package com.csgo.trading.vo.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开放平台 IP 白名单视图。
 * <p>
 * 附带令牌名称，方便管理页在未筛选令牌时也能看出归属。
 * </p>
 */
@Data
@Schema(description = "开放平台 IP 白名单")
public class OpenApiIpWhitelistVO {
    /** 主键 */
    @Schema(description = "主键")
    private Long id;
    /** 令牌 ID */
    @Schema(description = "令牌 ID")
    private Long tokenId;
    /** 令牌名称 */
    @Schema(description = "令牌名称")
    private String tokenName;
    /** 允许的 IP */
    @Schema(description = "允许的 IP")
    private String ip;
    /** 备注 */
    @Schema(description = "备注")
    private String remark;
    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}
