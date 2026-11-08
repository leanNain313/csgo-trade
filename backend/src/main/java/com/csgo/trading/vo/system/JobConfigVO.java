package com.csgo.trading.vo.system;

import lombok.Data;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 定时任务配置视图对象。
 * <p>
 * 展示系统中后台定时任务（如目录同步、未实现盈亏采样）的运行配置
 * 与最近一次执行状态，供管理员在任务管理页面查看与控制。
 * </p>
 */
@Data
@Schema(description = "定时任务配置视图对象")
public class JobConfigVO {
    /** 任务唯一标识，如 {@code catalog-sync} */
    @Schema(description = "任务唯一标识，如 catalog-sync")
    private String jobId;
    /** 任务显示名称 */
    @Schema(description = "任务显示名称")
    private String jobName;
    /** 任务功能描述 */
    @Schema(description = "任务功能描述")
    private String description;
    /** 执行逻辑编码，对应已注册的处理器 */
    @Schema(description = "执行逻辑编码")
    private String handler;
    /** 执行逻辑名称 */
    @Schema(description = "执行逻辑名称")
    private String handlerName;
    /** Cron 表达式，定义任务调度周期 */
    @Schema(description = "Cron 表达式，定义任务调度周期")
    private String cron;
    /** 任务是否启用 */
    @Schema(description = "任务是否启用")
    private boolean enabled;
    /** 最近一次执行时间 */
    @Schema(description = "最近一次执行时间")
    private LocalDateTime lastRunAt;
    /** 最近一次执行状态，如 SUCCESS、FAIL、RUNNING */
    @Schema(description = "最近一次执行状态，如 SUCCESS、FAIL、RUNNING")
    private String lastRunStatus;
    /** 最近一次执行的结果消息或错误摘要 */
    @Schema(description = "最近一次执行的结果消息或错误摘要")
    private String lastRunMessage;
    /** 预计下次执行时间的提示 */
    @Schema(description = "预计下次执行时间的提示")
    private LocalDateTime nextRunHint;
}
