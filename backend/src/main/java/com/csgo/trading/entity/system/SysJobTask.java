package com.csgo.trading.entity.system;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 任务中心统一任务实体，对应数据库表 {@code sys_job_task}。
 * <p>
 * 覆盖三类后台任务：管理员手动触发的定时任务、调度器自动触发的定时任务、
 * CSQAQ Redis 队列任务。状态从待执行流转到执行中，再落到已完成或失败。
 * </p>
 */
@Data
@TableName("sys_job_task")
public class SysJobTask {
    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 任务类型：MANUAL 手动 / SCHEDULED 定时 / QUEUE 队列 / PROBE 探活 */
    private String taskType;
    /** 任务展示名称 */
    private String taskName;
    /** 任务标识：定时任务为 jobId，队列任务为策略枚举名 */
    private String taskKey;
    /** 状态：PENDING 待执行 / RUNNING 执行中 / SUCCESS 已完成 / FAIL 失败 */
    private String status;
    /** 任务内容，执行参数 JSON */
    private String content;
    /** 任务描述 */
    private String description;
    /** 执行耗时，单位毫秒 */
    private Long costMs;
    /** 失败原因，最长 2000 字符 */
    private String errorMsg;
    /** 触发来源，与 taskType 同值域，便于区分入队与调度 */
    private String triggerType;
    /** 请求追踪 ID，队列任务与 Redis 消息对应 */
    private String requestId;
    /** 创建人，手动任务为登录用户名，系统任务为 system */
    private String creator;
    /** 开始执行时间 */
    private LocalDateTime startTime;
    /** 结束时间 */
    private LocalDateTime endTime;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
