package com.csgo.trading.vo.monitor;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 平台关注列表的用户筛选项。
 */
@Data
@Schema(description = "平台关注列表的用户筛选项")
public class PlatformWatchUserVO {
    /** 用户 ID */
    @Schema(description = "用户 ID")
    private Long userId;
    /** 用户名 */
    @Schema(description = "用户名")
    private String username;
}
