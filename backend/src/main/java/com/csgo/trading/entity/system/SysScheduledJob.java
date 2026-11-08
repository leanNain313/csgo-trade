package com.csgo.trading.entity.system;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 定时任务配置，对应数据库表 {@code sys_scheduled_job}。
 * <p>
 * 调度器启动时只读取这张表，不再从代码枚举初始化任务。新增任务在管理页写入一行，
 * {@link #handler} 必须是已经注册的执行逻辑编码。
 * </p>
 */
@Data
@TableName("sys_scheduled_job")
public class SysScheduledJob {
    /** 主键，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 任务标识，全表唯一，接口路径和调度键都用它 */
    private String jobId;
    /** 任务名称 */
    private String jobName;
    /** 任务说明 */
    private String description;
    /** 执行逻辑编码 */
    private String handler;
    /** Cron 表达式 */
    private String cron;
    /** 是否启用：1 启用，0 停用 */
    private Integer enabled;
    /** 最近一次执行时间 */
    private LocalDateTime lastRunAt;
    /** 最近一次执行状态，SUCCESS 或 FAIL */
    private String lastRunStatus;
    /** 最近一次执行结果 */
    private String lastRunMessage;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
