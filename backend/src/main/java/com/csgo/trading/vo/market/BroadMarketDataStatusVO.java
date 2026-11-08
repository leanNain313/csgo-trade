package com.csgo.trading.vo.market;

import lombok.Data;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 单个大盘数据源/数据集的同步状态视图。
 * <p>
 * 用于前端状态条展示最近成功时间、最近尝试时间、错误信息及是否过期。
 * </p>
 */
@Data
@Schema(description = "单个大盘数据源/数据集的同步状态视图")
public class BroadMarketDataStatusVO {
    /** 数据源标识 */
    @Schema(description = "数据源标识")
    private String source;
    /** 数据集标识 */
    @Schema(description = "数据集标识")
    private String dataset;
    /** 周期（K 线），可空 */
    @Schema(description = "周期（K 线），可空")
    private String period;
    /** 最近一次成功完成时间 */
    @Schema(description = "最近一次成功完成时间")
    private LocalDateTime lastSuccessAt;
    /** 最近一次尝试时间（含失败） */
    @Schema(description = "最近一次尝试时间（含失败）")
    private LocalDateTime lastAttemptAt;
    /** 最近错误信息，成功时可空 */
    @Schema(description = "最近错误信息，成功时可空")
    private String lastError;
    /** 是否已超过配置的新鲜度阈值 */
    @Schema(description = "是否已超过配置的新鲜度阈值")
    private boolean stale;
}
