package com.csgo.trading.controller.system;

import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.constant.PermissionCodes;
import com.csgo.trading.service.system.OperationLogService;
import com.csgo.trading.vo.system.OperationLogVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 业务操作日志查询接口控制器。
 * <p>
 * 为管理员提供系统内用户业务操作（购入、卖出、删除交易等 {@code @OperationLog} 标记操作）
 * 的审计日志查询能力，支持按操作类型、执行状态、时间范围筛选。
 * 所有接口统一挂载在 {@code /api/operation-log} 路径下。
 * </p>
 * <p>
 * 权限要求：类级别标注 {@link RequireAdmin}，仅管理员可访问。
 * 本控制器为只读查询，无 {@code @OperationLog} 或 {@code @AuthLog} 注解（避免递归记录）。
 * </p>
 */
@Tag(name = "操作日志", description = "操作日志列表与分页")
@RestController
@RequestMapping("/api/operation-log")
@RequiredArgsConstructor
@CrossOrigin
@RequirePermission(PermissionCodes.TRADE_LOG)
public class OperationLogController {

    private final OperationLogService operationLogService;

    /**
     * 按条件查询业务操作日志全量列表（不分页）。
     * <p>
     * 适用场景：管理后台需要导出或展示某一时间段内的全部操作记录，
     * 数据量较小时使用；大量数据时建议使用 {@link #getLogPage} 分页接口。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>解析筛选参数（操作类型、状态、起止日期）；</li>
     *   <li>从数据库查询符合条件的日志记录；</li>
     *   <li>转换为 {@link OperationLogVO} 并按创建时间倒序返回。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}（类级别生效）。
     * 日志：无操作日志注解（只读查询）。
     * </p>
     * @param operation  操作类型筛选，可选，对应 {@code @OperationLog} 的 value 字段
     *                   （如「饰品购入」「批量卖出」）；为 null 时不过滤
     * @param status     执行状态筛选，可选，通常为 {@code SUCCESS} 或 {@code FAIL}；为 null 时不过滤
     * @param startDate  查询起始日期，可选，格式 {@code yyyy-MM-dd}，含当天 00:00:00
     * @param endDate    查询截止日期，可选，格式 {@code yyyy-MM-dd}，含当天 23:59:59
     * @return 统一响应 {@link Result}，{@code data} 为 {@link OperationLogVO} 列表，
     *         每项包含 {@code id}、{@code userId}、{@code username}、{@code operation}、
     *         {@code method}（请求方法+路径）、{@code params}（请求参数摘要）、
     *         {@code result}（响应摘要）、{@code ip} 及归属地字段、{@code status}、
     *         {@code errorMsg}、{@code executionTime}（耗时毫秒）、{@code createTime}
     */
    @Operation(summary = "按条件查询业务操作日志全量列表（不分页）")
    @GetMapping("/list")
    public Result<List<OperationLogVO>> getLogList(
            @Parameter(description = "操作类型筛选，可选，对应 @OperationLog 的 value 字段 （如「饰品购入」「批量卖出」）；为 null 时不过滤") @RequestParam(required = false) String operation,
            @Parameter(description = "执行状态筛选，可选，通常为 SUCCESS 或 FAIL；为 null 时不过滤") @RequestParam(required = false) String status,
            @Parameter(description = "查询起始日期，可选，格式 yyyy-MM-dd，含当天 00:00:00") @RequestParam(required = false) String startDate,
            @Parameter(description = "查询截止日期，可选，格式 yyyy-MM-dd，含当天 23:59:59") @RequestParam(required = false) String endDate) {
        return Result.success(operationLogService.getLogList(operation, status, startDate, endDate));
    }

    /**
     * 按条件分页查询业务操作日志。
     * <p>
     * 适用场景：管理后台「操作日志」页面的表格展示，支持多维度筛选与翻页，
     * 是日常审计排查的主要入口。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>解析分页参数与筛选条件；</li>
     *   <li>执行分页查询并统计总记录数；</li>
     *   <li>封装为 {@link PageResult} 返回。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}（类级别生效）。
     * 日志：无操作日志注解（只读查询）。
     * </p>
     * @param current   当前页码，从 1 开始，默认 1
     * @param size      每页条数，默认 10
     * @param operation 操作类型筛选，可选，对应 {@code @OperationLog} 的 value 字段
     * @param status    执行状态筛选，可选，{@code SUCCESS} 或 {@code FAIL}
     * @param startDate 查询起始日期，可选，格式 {@code yyyy-MM-dd}
     * @param endDate   查询截止日期，可选，格式 {@code yyyy-MM-dd}
     * @return 统一响应 {@link Result}，{@code data} 为 {@link PageResult}{@code <OperationLogVO>}，
     *         包含 {@code total}、{@code current}、{@code size}、{@code records}
     */
    @Operation(summary = "按条件分页查询业务操作日志")
    @GetMapping("/page")
    public Result<PageResult<OperationLogVO>> getLogPage(
            @Parameter(description = "当前页码，从 1 开始，默认 1") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数，默认 10") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "操作类型筛选，可选，对应 @OperationLog 的 value 字段") @RequestParam(required = false) String operation,
            @Parameter(description = "执行状态筛选，可选，SUCCESS 或 FAIL") @RequestParam(required = false) String status,
            @Parameter(description = "查询起始日期，可选，格式 yyyy-MM-dd") @RequestParam(required = false) String startDate,
            @Parameter(description = "查询截止日期，可选，格式 yyyy-MM-dd") @RequestParam(required = false) String endDate) {
        return Result.success(operationLogService.getLogPage(current, size, operation, status, startDate, endDate));
    }
}
