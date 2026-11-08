package com.csgo.trading.vo.openapi;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开放平台令牌列表视图。
 * <p>
 * 不含摘要和明文。管理员只能看到前缀，用来区分令牌。
 * </p>
 */
@Data
@Schema(description = "开放平台令牌")
public class OpenApiTokenVO {
    /** 主键 */
    @Schema(description = "主键")
    private Long id;
    /** 归属用户 ID，NULL 表示平台令牌 */
    @Schema(description = "归属用户 ID，NULL 表示平台令牌")
    private Long userId;
    /** 调用方名称 */
    @Schema(description = "调用方名称")
    private String name;
    /** 明文令牌前 8 位 */
    @Schema(description = "明文令牌前 8 位")
    private String tokenPrefix;
    /** ENABLED 或 DISABLED */
    @Schema(description = "ENABLED 或 DISABLED")
    private String status;
    /** 1 表示全 IP 开放，0 表示只允许白名单 */
    @Schema(description = "1 表示全 IP 开放，0 表示只允许白名单")
    private Integer allowAllIp;
    /** 备注 */
    @Schema(description = "备注")
    private String remark;
    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    /** 更新时间 */
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
