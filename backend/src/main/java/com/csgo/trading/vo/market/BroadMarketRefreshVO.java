package com.csgo.trading.vo.market;

import lombok.Data;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 大盘数据手动/定时刷新结果视图。
 * <p>
 * 汇总 SteamDT 概览与各周期 K 线同步成败，供管理端与大盘页提示。
 * </p>
 */
@Data
@Schema(description = "大盘数据手动/定时刷新结果视图")
public class BroadMarketRefreshVO {
    /** 本次刷新完成时间 */
    @Schema(description = "本次刷新完成时间")
    private LocalDateTime lastRefreshedAt;
    /** 执行摘要文案 */
    @Schema(description = "执行摘要文案")
    private String message;
    /** CSQAQ 指数拉取是否成功（若本流程包含） */
    @Schema(description = "CSQAQ 指数拉取是否成功（若本流程包含）")
    private boolean indexOk;
    /** 全部配置的 K 线周期是否均成功 */
    @Schema(description = "全部配置的 K 线周期是否均成功")
    private boolean klineOk;
    /** SteamDT summary 是否成功 */
    @Schema(description = "SteamDT summary 是否成功")
    private boolean summaryOk;
    /** 成功的 K 线周期数 */
    @Schema(description = "成功的 K 线周期数")
    private int klineSuccessCount;
    /** 配置的 K 线周期总数 */
    @Schema(description = "配置的 K 线周期总数")
    private int klineTotalCount;
}
