package com.csgo.trading.controller.trade;

import com.csgo.trading.annotation.OperationLog;

import com.csgo.trading.common.PageResult;

import com.csgo.trading.common.Result;

import com.csgo.trading.dto.trade.ItemBindDTO;

import com.csgo.trading.dto.trade.ItemPurchaseDTO;

import com.csgo.trading.dto.trade.ItemSellDTO;

import com.csgo.trading.dto.trade.ItemBatchPurchaseDTO;

import com.csgo.trading.dto.trade.ItemBatchSellDTO;

import com.csgo.trading.dto.trade.TransactionUpdateDTO;

import com.csgo.trading.service.trade.ItemService;

import com.csgo.trading.vo.trade.ItemVO;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 饰品库存与交易操作接口控制器。
 * <p>
 * 面向当前登录用户提供饰品购入、卖出、批量交易、交易记录修正、库存查询，
 * 以及历史饰品与 CSQAQ 目录的绑定能力。所有接口统一挂载在 {@code /api/item} 路径下。
 * </p>
 * <p>
 * 权限说明：所有接口均要求用户已登录（通过 {@code UserContext} 获取当前用户 ID）；
 * 写操作额外标注 {@link OperationLog}，操作完成后将自动记录业务操作日志（含操作类型、描述、
 * 请求参数摘要及执行结果）。本控制器无 {@link com.csgo.trading.annotation.RequireAdmin} 限制。
 * </p>
 */

@Tag(name = "饰品库存", description = "购入、出售、库存查询与目录绑定")
@RestController

@RequestMapping("/api/item")

@RequiredArgsConstructor

@CrossOrigin

public class ItemController {

    private final ItemService itemService;

    /**
     * 购入单个饰品并生成购入交易记录。
     * <p>
     * 适用场景：用户在「单笔购入」表单中录入一件饰品的 CSQAQ 目录 ID、二级分类、
     * 计数类型、磨损程度、购入价格及购入时间后提交。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验 DTO 必填字段（{@code goodId}、{@code categoryL2Id}、{@code price} 等）；</li>
     *   <li>根据 CSQAQ 目录 ID 回填饰品名称等元数据；</li>
     *   <li>创建库存记录与对应的 PURCHASE 类型交易流水；</li>
     *   <li>触发相关统计缓存失效（由服务层负责）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户；无管理员限制。
     * 日志：{@link OperationLog}，记录操作类型「饰品购入」，描述「购入单个饰品」。
     * </p>
     * @param dto 单笔购入请求体，经 {@code @Valid} 校验。必填：{@code goodId}（CSQAQ 饰品 ID）、
     *            {@code categoryL2Id}（二级分类 ID）、{@code counterType}（计数类型，如普通/暗金）、
     *            {@code wearLevel}（磨损程度）、{@code price}（购入价格，≥ 0.01）、
     *            {@code transactionTime}（购入时间）。可选兼容字段：{@code itemName}、{@code itemTypeId}
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "购入单个饰品并生成购入交易记录")
    @PostMapping("/purchase")

    @OperationLog(value = "饰品购入", description = "购入单个饰品")

    public Result<Void> purchaseItem(@Valid @RequestBody ItemPurchaseDTO dto) {

        itemService.purchaseItem(dto);

        return Result.success();

    }

    /**
     * 批量购入多件饰品。
     * <p>
     * 适用场景：用户一次性录入多笔相同或不同饰品的购入信息（如开箱后批量记账），
     * 减少重复提交次数。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验批量请求体及其中每条购入明细；</li>
     *   <li>在事务内逐条创建库存与交易记录；</li>
     *   <li>任一条失败则整体回滚（由服务层事务策略决定）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户；无管理员限制。
     * 日志：{@link OperationLog}，记录操作类型「批量购入」，描述「批量购入饰品」。
     * </p>
     * @param dto 批量购入请求体，包含购入明细列表，每条明细字段约束同 {@link ItemPurchaseDTO}
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "批量购入多件饰品")
    @PostMapping("/batch-purchase")

    @OperationLog(value = "批量购入", description = "批量购入饰品")

    public Result<Void> batchPurchaseItems(@Valid @RequestBody ItemBatchPurchaseDTO dto) {

        itemService.batchPurchaseItems(dto);

        return Result.success();

    }

    /**
     * 卖出单个库存饰品并生成卖出交易记录。
     * <p>
     * 适用场景：用户将一件持有中的饰品标记为已售出，录入卖出价格、平台手续费率及卖出时间，
     * 系统自动计算盈亏金额与盈亏率。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验饰品 ID 归属当前用户且处于可售状态；</li>
     *   <li>创建 SELL 类型交易流水并计算 profit/profitRate；</li>
     *   <li>更新库存状态为已售出。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅能卖出本人库存。
     * 日志：{@link OperationLog}，记录操作类型「饰品卖出」，描述「卖出单个饰品」。
     * </p>
     * @param dto 单笔卖出请求体，经 {@code @Valid} 校验。须包含 {@code itemId}（库存记录 ID）、
     *            {@code price}（卖出价格）、{@code transactionTime}（卖出时间），
     *            及可选 {@code platformFeeRate}（平台手续费率）
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "卖出单个库存饰品并生成卖出交易记录")
    @PostMapping("/sell")

    @OperationLog(value = "饰品卖出", description = "卖出单个饰品")

    public Result<Void> sellItem(@Valid @RequestBody ItemSellDTO dto) {

        itemService.sellItem(dto);

        return Result.success();

    }

    /**
     * 批量卖出多件库存饰品。
     * <p>
     * 适用场景：用户一次性标记多件饰品为已售出（如批量清仓），
     * 每条明细独立计算盈亏后统一提交。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验批量请求体及每条卖出明细的归属与状态；</li>
     *   <li>在事务内逐条完成卖出与盈亏计算；</li>
     *   <li>触发统计缓存更新。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅能卖出本人库存。
     * 日志：{@link OperationLog}，记录操作类型「批量卖出」，描述「批量卖出饰品」。
     * </p>
     * @param dto 批量卖出请求体，包含卖出明细列表，每条须含 {@code itemId}、{@code price}、
     *            {@code transactionTime} 及可选 {@code platformFeeRate}
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "批量卖出多件库存饰品")
    @PostMapping("/batch-sell")

    @OperationLog(value = "批量卖出", description = "批量卖出饰品")

    public Result<Void> batchSellItems(@Valid @RequestBody ItemBatchSellDTO dto) {

        itemService.batchSellItems(dto);

        return Result.success();

    }

    /**
     * 修改已有交易记录的信息。
     * <p>
     * 适用场景：用户录入错误或需要补录平台手续费、修正交易时间/价格时，
     * 对历史购入或卖出流水进行更正（不删除原记录，直接更新字段）。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验交易记录 ID 归属当前用户；</li>
     *   <li>更新可修改字段（价格、时间、手续费率等）；</li>
     *   <li>重新计算关联合库存的盈亏数据；</li>
     *   <li>失效相关统计缓存。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅能修改本人交易记录。
     * 日志：{@link OperationLog}，记录操作类型「修改交易记录」，描述「修改交易记录信息」。
     * </p>
     * @param dto 交易更新请求体，须包含 {@code id}（交易记录主键）及待更新的字段
     *            （如 {@code price}、{@code transactionTime}、{@code platformFeeRate}）
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "修改已有交易记录的信息")
    @PutMapping("/transaction")

    @OperationLog(value = "修改交易记录", description = "修改交易记录信息")

    public Result<Void> updateTransaction(@Valid @RequestBody TransactionUpdateDTO dto) {

        itemService.updateTransaction(dto);

        return Result.success();

    }

    /**
     * 获取当前用户全部持有中（未售出）的库存饰品列表。
     * <p>
     * 适用场景：库存总览页面、需要完整列表而非分页的场景。
     * 数据量较大时建议使用 {@link #getInventoryPage(Long, Long, Long, String)} 分页接口。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>从 {@code UserContext} 获取当前用户 ID；</li>
     *   <li>查询该用户所有未售出库存记录；</li>
     *   <li>附带饰品名称、类型、磨损、购入价等展示字段后返回。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅返回本人库存。
     * 日志：无 {@code @OperationLog} 注解（只读查询）。
     * </p>
     * @return 统一响应 {@link Result}，{@code data} 为 {@link ItemVO} 列表，
     *         每项包含库存 ID、饰品名称、类型、磨损、购入价格、购入时间、
     *         CSQAQ 目录绑定状态等字段
     */

    @Operation(summary = "获取当前用户全部持有中（未售出）的库存饰品列表")
    @GetMapping("/inventory")

    public Result<List<ItemVO>> getInventoryItems() {

        return Result.success(itemService.getInventoryItems());

    }

    /**
     * 分页查询当前用户的持有中库存饰品。
     * <p>
     * 适用场景：库存管理页面的表格展示，支持按饰品类型和名称关键字筛选，
     * 避免一次性加载大量数据。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>解析分页参数与筛选条件；</li>
     *   <li>按当前用户 ID 及筛选条件查询未售出库存；</li>
     *   <li>封装为 {@link PageResult} 返回（含 total、current、size、records）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅返回本人库存。
     * 日志：无 {@code @OperationLog} 注解（只读查询）。
     * </p>
     * @param current    当前页码，从 1 开始，默认 1
     * @param size       每页条数，默认 10，建议不超过 100
     * @param itemTypeId 饰品类型 ID 筛选条件，可选；为 null 时不按类型过滤
     * @param itemName   饰品名称关键字，可选，支持模糊匹配；为 null 或空串时不按名称过滤
     * @return 统一响应 {@link Result}，{@code data} 为 {@link PageResult}{@code <ItemVO>}，
     *         包含 {@code total}（总记录数）、{@code current}、{@code size}、
     *         {@code records}（当前页 {@link ItemVO} 列表）
     */

    @Operation(summary = "分页查询当前用户的持有中库存饰品")
    @GetMapping("/inventory/page")

    public Result<PageResult<ItemVO>> getInventoryPage(

            @Parameter(description = "当前页码，从 1 开始，默认 1") @RequestParam(defaultValue = "1") Long current,

            @Parameter(description = "每页条数，默认 10，建议不超过 100") @RequestParam(defaultValue = "10") Long size,

            @Parameter(description = "饰品类型 ID 筛选条件，可选；为 null 时不按类型过滤") @RequestParam(required = false) Long itemTypeId,

            @Parameter(description = "饰品名称关键字，可选，支持模糊匹配；为 null 或空串时不按名称过滤") @RequestParam(required = false) String itemName) {

        return Result.success(itemService.getInventoryPage(current, size, itemTypeId, itemName));

    }

    /**
     * 为历史库存饰品绑定 CSQAQ 目录 ID。
     * <p>
     * 适用场景：早期录入的饰品未关联 CSQAQ 行情目录，导致无法自动拉取市价与浮盈统计；
     * 用户或管理员通过本接口将库存记录与正确的 {@code goodId} 建立映射。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验库存记录归属当前用户；</li>
     *   <li>校验 CSQAQ 目录 ID 在本地目录中存在且有效；</li>
     *   <li>更新库存记录的 {@code goodId} 及关联元数据；</li>
     *   <li>触发价格刷新与浮盈重算（由服务层负责）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅能绑定本人库存记录。
     * 日志：{@link OperationLog}，记录操作类型「绑定目录饰品」，描述「为历史饰品绑定CSQAQ目录ID」。
     * </p>
     * @param dto 绑定请求体，须包含 {@code itemId}（库存记录 ID）与 {@code goodId}（CSQAQ 饰品目录 ID）
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "为历史库存饰品绑定 CSQAQ 目录 ID")
    @PutMapping("/bind")

    @OperationLog(value = "绑定目录饰品", description = "为历史饰品绑定CSQAQ目录ID")

    public Result<Void> bindMarketItem(@Valid @RequestBody ItemBindDTO dto) {

        itemService.bindMarketItem(dto);

        return Result.success();

    }

}

