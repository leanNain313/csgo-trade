package com.csgo.trading.service.system.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.entity.system.OperationLogEntity;
import com.csgo.trading.mapper.system.OperationLogMapper;
import com.csgo.trading.service.system.OperationLogService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.system.OperationLogVO;
import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 操作日志查询服务实现，检索饰品购入、卖出、导入等操作的审计记录。
 * 非管理员强制按 UserContext 当前用户过滤；无 Redis 缓存，直查 operation_log 表。
 */
@Service
@RequiredArgsConstructor
public class OperationLogServiceImpl implements OperationLogService {

    private final OperationLogMapper operationLogMapper;

    /**
     * 全量查询操作日志，筛选条件与分页接口一致。
     * @param operation 操作类型前缀
     * @param status 执行状态
     * @param startDate 起始日期 yyyy-MM-dd
     * @param endDate 结束日期 yyyy-MM-dd
     * @return 操作日志视图列表
     */
    @Override
    public List<OperationLogVO> getLogList(String operation, String status, String startDate, String endDate) {
        LambdaQueryWrapper<OperationLogEntity> wrapper = buildQueryWrapper(operation, status, startDate, endDate);
        List<OperationLogEntity> logs = operationLogMapper.selectList(wrapper);
        return logs.stream()
                .map(log -> BeanUtil.copyProperties(log, OperationLogVO.class))
                .collect(Collectors.toList());
    }

    /**
     * 分页查询操作日志，用于管理后台或用户历史页。
     * @param current 页码
     * @param size 每页条数
     * @param operation 操作类型前缀
     * @param status 执行状态
     * @param startDate 起始日期
     * @param endDate 结束日期
     * @return 分页结果
     */
    @Override
    public PageResult<OperationLogVO> getLogPage(Long current, Long size, String operation, String status, String startDate, String endDate) {
        Page<OperationLogEntity> page = new Page<>(current, size);
        LambdaQueryWrapper<OperationLogEntity> wrapper = buildQueryWrapper(operation, status, startDate, endDate);
        Page<OperationLogEntity> resultPage = operationLogMapper.selectPage(page, wrapper);

        List<OperationLogVO> records = resultPage.getRecords().stream()
                .map(log -> BeanUtil.copyProperties(log, OperationLogVO.class))
                .collect(Collectors.toList());

        return new PageResult<>(records, resultPage.getTotal(), resultPage.getCurrent(), resultPage.getSize());
    }

    /**
     * 构建操作日志查询条件：非管理员限定 userId；支持操作前缀、状态、日期区间及倒序时间。
     * @param operation 操作类型前缀，likeRight 匹配
     * @param status 状态精确匹配
     * @param startDate 含当天 00:00:00
     * @param endDate 含当天 23:59:59
     * @return MyBatis-Plus 查询包装器
     */
    private LambdaQueryWrapper<OperationLogEntity> buildQueryWrapper(String operation, String status,
                                                                     String startDate, String endDate) {
        LambdaQueryWrapper<OperationLogEntity> wrapper = new LambdaQueryWrapper<>();

        if (!UserContext.isAdmin()) {
            wrapper.eq(OperationLogEntity::getUserId, UserContext.getUserId());
        }

        if (StrUtil.isNotBlank(operation)) {
            wrapper.likeRight(OperationLogEntity::getOperation, operation);
        }

        if (StrUtil.isNotBlank(status)) {
            wrapper.eq(OperationLogEntity::getStatus, status);
        }

        if (StrUtil.isNotBlank(startDate)) {
            LocalDateTime startDateTime = LocalDate.parse(startDate).atStartOfDay();
            wrapper.ge(OperationLogEntity::getCreateTime, startDateTime);
        }

        if (StrUtil.isNotBlank(endDate)) {
            LocalDateTime endDateTime = LocalDate.parse(endDate).atTime(LocalTime.MAX);
            wrapper.le(OperationLogEntity::getCreateTime, endDateTime);
        }

        wrapper.orderByDesc(OperationLogEntity::getCreateTime);
        return wrapper;
    }
}
