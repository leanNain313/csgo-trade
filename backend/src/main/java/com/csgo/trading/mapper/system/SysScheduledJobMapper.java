package com.csgo.trading.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.system.SysScheduledJob;

/**
 * 定时任务配置数据访问，映射表 {@code sys_scheduled_job}。
 * <p>
 * 调度器和管理页通过条件构造器读写，不另写 SQL。
 * </p>
 */
public interface SysScheduledJobMapper extends BaseMapper<SysScheduledJob> {
}
