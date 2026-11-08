package com.csgo.trading.dto.monitor;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 平台关注页手动导入一根饰品的 K 线。
 * 不调用外部爬取，只把页面粘贴或上传的 JSON 写入对应周期。
 */
@Data
@Schema(description = "平台关注页手动导入一根饰品的 K 线")
public class PlatformWatchManualSyncDTO {
    /** 当前行饰品 good_id。 */
    @Schema(description = "当前行饰品 good_id", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择饰品")
    @Min(value = 1, message = "请选择饰品")
    private Integer goodId;
    /** K 线种类：1hour 小时、1day 日、1week 周。 */
    @Schema(description = "K 线种类：1hour 小时、1day 日、1week 周", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请选择K线种类")
    @Pattern(regexp = "1hour|1day|1week", message = "K线种类仅支持小时、日、周")
    private String period;
    /** 粘贴或上传的 JSON 文本，根对象含 data 数组。 */
    @Schema(description = "粘贴或上传的 JSON 文本，根对象含 data 数组", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请粘贴或上传 JSON")
    @Size(max = 20000000, message = "JSON 过大")
    private String payload;
}
