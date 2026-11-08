package com.csgo.trading.vo.system;

import lombok.Data;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 任务抽屉最近任务结果。
 * 固定返回最新若干条，以及待执行、执行中合计数量，供右上角徽标展示。
 */
@Data
@Schema(description = "任务抽屉最近任务结果")
public class TaskRecentVO {
    /** 按 ID 倒序的最近任务 */
    @Schema(description = "按 ID 倒序的最近任务")
    private List<SysJobTaskVO> records;
    /** 待执行与执行中的任务数 */
    @Schema(description = "待执行与执行中的任务数")
    private Long runningCount;
}
