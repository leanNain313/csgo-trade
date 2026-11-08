package com.csgo.trading.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.system.OperationLogEntity;

/**
 * 操作审计日志数据访问层，映射数据库表 {@code operation_log} 至实体 {@link OperationLogEntity}。
 * <p>
 * 继承 MyBatis-Plus {@link BaseMapper} 提供标准 CRUD 操作，由 AOP 切面在 API 调用
 * 完成后异步写入日志记录。管理员可通过 Service 层按时间、用户、操作类型分页查询。
 * 典型用法：由操作日志切面及 {@link com.csgo.trading.service.system.impl.OperationLogServiceImpl} 注入调用。
 * </p>
 */
public interface OperationLogMapper extends BaseMapper<OperationLogEntity> {
}
