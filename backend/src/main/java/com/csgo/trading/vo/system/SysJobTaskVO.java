package com.csgo.trading.vo.system;

import lombok.Data;

import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 任务中心任务视图，对应 {@link com.csgo.trading.entity.system.SysJobTask} 的对外字段。
 * 管理端列表、详情与右上角抽屉共用，不暴露持久化层对象。
 */
@Data
@Schema(description = "任务中心任务视图，对应 SysJobTask 的对外字段")
public class SysJobTaskVO {
    /** 任务 ID */
    @Schema(description = "任务 ID")
    private Long id;
    /** 任务类型：MANUAL / SCHEDULED / QUEUE */
    @Schema(description = "任务类型：MANUAL / SCHEDULED / QUEUE")
    private String taskType;
    /** 任务名称 */
    @Schema(description = "任务名称")
    private String taskName;
    /** 任务标识：jobId 或队列策略名 */
    @Schema(description = "任务标识：jobId 或队列策略名")
    private String taskKey;
    /** 状态：PENDING / RUNNING / SUCCESS / FAIL */
    @Schema(description = "状态：PENDING / RUNNING / SUCCESS / FAIL")
    private String status;
    /** 任务内容 JSON */
    @Schema(description = "任务内容 JSON")
    private String content;
    /** 任务描述 */
    @Schema(description = "任务描述")
    private String description;
    /** 执行耗时，毫秒 */
    @Schema(description = "执行耗时，毫秒")
    private Long costMs;
    /** 失败原因 */
    @Schema(description = "失败原因")
    private String errorMsg;
    /** 触发来源 */
    @Schema(description = "触发来源")
    private String triggerType;
    /** 请求追踪 ID */
    @Schema(description = "请求追踪 ID")
    private String requestId;
    /** 创建人 */
    @Schema(description = "创建人")
    private String creator;
    /** 开始时间 */
    @Schema(description = "开始时间")
    private LocalDateTime startTime;
    /** 结束时间 */
    @Schema(description = "结束时间")
    private LocalDateTime endTime;
    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    /** 更新时间 */
    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
