package com.csgo.trading.dto.monitor;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 平台关注页手动同步所选饰品 K 线。
 * 只接受页面勾选的 good_id，不允许用空列表表示全平台。
 */
@Data
@Schema(description = "平台关注页手动同步所选饰品 K 线")
public class PlatformWatchSyncDTO {
    /** 勾选的饰品 good_id，至少一个。 */
    @Schema(description = "勾选的饰品 good_id，至少一个", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "请先选择饰品")
    private List<Integer> goodIds;
}
