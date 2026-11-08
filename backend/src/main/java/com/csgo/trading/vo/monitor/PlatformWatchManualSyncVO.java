package com.csgo.trading.vo.monitor;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 平台关注页手动导入 K 线的结果。
 * 同一周期桶内多根会合并成一根后再计数。
 */
@Data
@Schema(description = "平台关注页手动导入 K 线的结果")
public class PlatformWatchManualSyncVO {
    /** 实际写入条数。 */
    @Schema(description = "实际写入条数")
    private Integer saved;
}
