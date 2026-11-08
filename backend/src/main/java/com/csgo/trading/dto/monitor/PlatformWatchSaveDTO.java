package com.csgo.trading.dto.monitor;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 平台把一件目录饰品加入自己的关注。
 * <p>
 * 只提交 goodId。名称、图片和磨损由服务层从市场目录拷贝。归属固定为平台，不进入某个登录用户的分组。
 * </p>
 */
@Data
@Schema(description = "平台把一件目录饰品加入自己的关注")
public class PlatformWatchSaveDTO {
    /** CSQAQ 饰品 good_id，必须是已启用的市场目录条目 */
    @Schema(description = "CSQAQ 饰品 good_id，必须是已启用的市场目录条目", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "饰品不能为空")
    private Integer goodId;
}
