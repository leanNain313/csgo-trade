package com.csgo.trading.vo.system;

import lombok.Data;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 任务中心分页结果。
 * 在分页字段之外附带进行中数量，供列表页与徽标共用一次查询结果。
 */
@Data
@Schema(description = "任务中心分页结果")
public class TaskCenterPageVO {
    /** 当前页任务 */
    @Schema(description = "当前页任务")
    private List<SysJobTaskVO> records;
    /** 符合筛选条件的总条数 */
    @Schema(description = "符合筛选条件的总条数")
    private Long total;
    /** 当前页码，从 1 开始 */
    @Schema(description = "当前页码，从 1 开始")
    private Long current;
    /** 每页条数 */
    @Schema(description = "每页条数")
    private Long size;
    /** 待执行与执行中的任务数，不受当前筛选条件影响 */
    @Schema(description = "待执行与执行中的任务数，不受当前筛选条件影响")
    private Long runningCount;
}
