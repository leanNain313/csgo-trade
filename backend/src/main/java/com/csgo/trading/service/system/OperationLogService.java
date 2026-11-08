package com.csgo.trading.service.system;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.vo.system.OperationLogVO;

import java.util.List;

/**
 * 操作日志查询服务接口，记录并检索用户在 CSGO 饰品交易系统中的关键操作轨迹。
 * 涵盖购入、卖出、目录导入等写操作，支持按操作类型、状态与日期范围筛选；普通用户仅可见本人日志。
 */
public interface OperationLogService {
    /**
     * 按条件查询操作日志全量列表，用于导出或小数据量场景。
     * 非管理员自动限定为当前用户 ID；支持操作类型前缀匹配、状态精确匹配及创建时间区间过滤。
     * @param operation 操作类型前缀，如 BUY、SELL、IMPORT，为空则不过滤
     * @param status 执行状态，如 SUCCESS 或 FAIL，为空则不过滤
     * @param startDate 起始日期（yyyy-MM-dd），含当天 00:00:00，为空则不限
     * @param endDate 结束日期（yyyy-MM-dd），含当天 23:59:59，为空则不限
     * @return 操作日志视图列表，按创建时间倒序
     */
    List<OperationLogVO> getLogList(String operation, String status, String startDate, String endDate);

    /**
     * 分页查询操作日志，用于管理后台或用户操作历史页。
     * 筛选逻辑与 getLogList 一致，额外支持 current/size 分页参数。
     * @param current 当前页码，从 1 开始
     * @param size 每页条数
     * @param operation 操作类型前缀，为空则不过滤
     * @param status 执行状态，为空则不过滤
     * @param startDate 起始日期（yyyy-MM-dd），为空则不限
     * @param endDate 结束日期（yyyy-MM-dd），为空则不限
     * @return 分页结果，含操作日志视图列表与总条数
     */
    PageResult<OperationLogVO> getLogPage(Long current, Long size, String operation, String status, String startDate, String endDate);
}
