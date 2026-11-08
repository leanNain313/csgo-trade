package com.csgo.trading.vo.monitor;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 从库存导入监控饰品的结果。
 * <p>
 * {@code addedCount} 是本次新写入的条数，{@code skippedCount} 是分组里已经有、因此跳过的条数。
 * </p>
 */
@Data
@Schema(description = "从库存导入监控饰品的结果")
public class ItemMonitorImportVO {
    /** 本次新加入监控的饰品数量 */
    @Schema(description = "本次新加入监控的饰品数量")
    private Integer addedCount;
    /** 当前分组已存在、未重复写入的数量 */
    @Schema(description = "当前分组已存在、未重复写入的数量")
    private Integer skippedCount;
}
