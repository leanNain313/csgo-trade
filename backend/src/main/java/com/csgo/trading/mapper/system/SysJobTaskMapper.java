package com.csgo.trading.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.system.SysJobTask;

/**
 * 任务中心数据访问层，映射表 {@code sys_job_task} 至实体 {@link SysJobTask}。
 * <p>
 * 继承 MyBatis-Plus {@link BaseMapper} 提供插入、按主键更新与分页查询。
 * 状态流转与重试规则在 {@link com.csgo.trading.service.system.impl.SysJobTaskServiceImpl}，本接口不写 SQL。
 * </p>
 */
public interface SysJobTaskMapper extends BaseMapper<SysJobTask> {
}
