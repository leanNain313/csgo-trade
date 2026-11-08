package com.csgo.trading.controller.trade;

import com.csgo.trading.annotation.OperationLog;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.service.trade.TransactionService;
import com.csgo.trading.vo.trade.TransactionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 交易流水记录查询与删除接口控制器。
 * <p>
 * 面向当前登录用户提供历史购入/卖出交易流水的列表查询、分页浏览及单条删除能力，
 * 是「交易记录」页面的主要数据入口。所有接口统一挂载在 {@code /api/transaction} 路径下。
 * </p>
 * <p>
 * 权限说明：所有接口均要求用户已登录，仅能访问和操作本人交易记录。
 * 删除操作标注 {@link OperationLog}，将自动记录业务操作日志。
 * 无 {@link com.csgo.trading.annotation.RequireAdmin} 限制。
 * </p>
 */
@Tag(name = "交易记录", description = "交易记录查询与删除")
@RestController
@RequestMapping("/api/transaction")
@RequiredArgsConstructor
@CrossOrigin
public class TransactionController {

    private final TransactionService transactionService;

    /**
     * 按多维度条件查询当前用户的全部交易流水（不分页）。
     * <p>
     * 适用场景：需要导出或一次性展示某段时间内全部交易记录的场景；
     * 数据量较大时建议使用 {@link #getTransactionPage} 分页接口。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>从 {@code UserContext} 获取当前用户 ID；</li>
     *   <li>按饰品类型、交易类型、名称关键字、日期范围等条件筛选；</li>
     *   <li>关联库存与饰品元数据，计算并填充盈亏字段；</li>
     *   <li>按交易时间倒序返回完整列表。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅返回本人交易记录。
     * 日志：无 {@code @OperationLog} 注解（只读查询）。
     * </p>
     * @param itemTypeId      饰品类型 ID 筛选，可选；为 null 时不过滤
     * @param transactionType 交易类型筛选，可选，通常为 {@code PURCHASE}（购入）或 {@code SELL}（卖出）
     * @param itemName        饰品名称关键字，可选，模糊匹配
     * @param startDate       查询起始日期，可选，格式 {@code yyyy-MM-dd}
     * @param endDate         查询截止日期，可选，格式 {@code yyyy-MM-dd}
     * @return 统一响应 {@link Result}，{@code data} 为 {@link TransactionVO} 列表，
     *         每项包含 {@code id}、{@code itemId}、{@code itemName}、{@code typeName}、
     *         {@code counterType}、{@code wearLevel}、{@code transactionType}、
     *         {@code price}、{@code transactionTime}、{@code platformFeeRate}、
     *         {@code profit}（卖出时的盈亏金额）、{@code profitRate}（卖出时的盈亏率）
     */
    @Operation(summary = "按多维度条件查询当前用户的全部交易流水（不分页）")
    @GetMapping("/list")
    public Result<List<TransactionVO>> getTransactionList(
            @Parameter(description = "饰品类型 ID 筛选，可选；为 null 时不过滤") @RequestParam(required = false) Long itemTypeId,
            @Parameter(description = "交易类型筛选，可选，通常为 PURCHASE（购入）或 SELL（卖出）") @RequestParam(required = false) String transactionType,
            @Parameter(description = "饰品名称关键字，可选，模糊匹配") @RequestParam(required = false) String itemName,
            @Parameter(description = "查询起始日期，可选，格式 yyyy-MM-dd") @RequestParam(required = false) String startDate,
            @Parameter(description = "查询截止日期，可选，格式 yyyy-MM-dd") @RequestParam(required = false) String endDate) {
        return Result.success(transactionService.getTransactionList(itemTypeId, transactionType, itemName, startDate, endDate));
    }

    /**
     * 按多维度条件分页查询当前用户的交易流水。
     * <p>
     * 适用场景：「交易记录」页面的表格展示，支持按类型、名称、日期范围筛选并翻页浏览。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>解析分页参数与筛选条件；</li>
     *   <li>限定当前用户 ID 后执行分页查询；</li>
     *   <li>填充盈亏等衍生字段；</li>
     *   <li>封装为 {@link PageResult} 返回。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅返回本人交易记录。
     * 日志：无 {@code @OperationLog} 注解（只读查询）。
     * </p>
     * @param current         当前页码，从 1 开始，默认 1
     * @param size            每页条数，默认 10
     * @param itemTypeId      饰品类型 ID 筛选，可选
     * @param transactionType 交易类型筛选，可选，{@code PURCHASE} 或 {@code SELL}
     * @param itemName        饰品名称关键字，可选，模糊匹配
     * @param startDate       查询起始日期，可选，格式 {@code yyyy-MM-dd}
     * @param endDate         查询截止日期，可选，格式 {@code yyyy-MM-dd}
     * @return 统一响应 {@link Result}，{@code data} 为 {@link PageResult}{@code <TransactionVO>}，
     *         包含 {@code total}、{@code current}、{@code size}、{@code records}
     */
    @Operation(summary = "按多维度条件分页查询当前用户的交易流水")
    @GetMapping("/page")
    public Result<PageResult<TransactionVO>> getTransactionPage(
            @Parameter(description = "当前页码，从 1 开始，默认 1") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数，默认 10") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "饰品类型 ID 筛选，可选") @RequestParam(required = false) Long itemTypeId,
            @Parameter(description = "交易类型筛选，可选，PURCHASE 或 SELL") @RequestParam(required = false) String transactionType,
            @Parameter(description = "饰品名称关键字，可选，模糊匹配") @RequestParam(required = false) String itemName,
            @Parameter(description = "查询起始日期，可选，格式 yyyy-MM-dd") @RequestParam(required = false) String startDate,
            @Parameter(description = "查询截止日期，可选，格式 yyyy-MM-dd") @RequestParam(required = false) String endDate) {
        return Result.success(transactionService.getTransactionPage(current, size, itemTypeId, transactionType, itemName, startDate, endDate));
    }

    /**
     * 删除指定交易流水记录。
     * <p>
     * 适用场景：用户误录入或需要撤销某条购入/卖出记录时，通过删除交易流水纠正数据。
     * 删除购入流水将同步移除对应库存记录；删除卖出流水将恢复库存为持有状态（由服务层策略决定）。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验交易记录 ID 归属当前用户；</li>
     *   <li>根据交易类型执行关联库存的级联处理；</li>
     *   <li>删除交易记录；</li>
     *   <li>失效相关统计与日历缓存。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅能删除本人交易记录。
     * 日志：{@link OperationLog}，记录操作类型「删除交易记录」，描述「删除交易记录」。
     * </p>
     * @param id 待删除交易记录的主键 ID，路径变量，不可为空，须为当前用户拥有的有效记录
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */
    @Operation(summary = "删除指定交易流水记录")
    @DeleteMapping("/{id}")
    @OperationLog(value = "删除交易记录", description = "删除交易记录")
    public Result<Void> deleteTransaction(@Parameter(description = "待删除交易记录的主键 ID，路径变量，不可为空，须为当前用户拥有的有效记录") @PathVariable Long id) {
        transactionService.deleteTransaction(id);
        return Result.success();
    }
}
