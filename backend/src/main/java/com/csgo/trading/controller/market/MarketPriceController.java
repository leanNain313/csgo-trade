package com.csgo.trading.controller.market;

import com.csgo.trading.common.Result;

import com.csgo.trading.service.market.MarketPriceService;

import com.csgo.trading.util.UserContext;

import com.csgo.trading.vo.trade.InventoryGroupVO;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;

import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 饰品市场价格与库存估值接口控制器。
 * <p>
 * 面向当前登录用户提供库存饰品的市价刷新，以及按饰品聚合的库存分组视图
 * （含当前市价、浮盈/浮亏汇总）。市价与饰品监控共用 10 分钟缓存。所有接口统一挂载在 {@code /api/price} 路径下。
 * </p>
 * <p>
 * 权限说明：所有接口均要求用户已登录，通过 {@code UserContext} 限定仅操作本人库存数据。
 * 本控制器无 {@link com.csgo.trading.annotation.RequireAdmin} 限制，
 * 也未使用 {@code @OperationLog} 或 {@code @AuthLog}。
 * </p>
 */

@Tag(name = "市价刷新", description = "库存市价刷新与分组库存")
@RestController

@RequestMapping("/api/price")

@RequiredArgsConstructor

@CrossOrigin

public class MarketPriceController {

    private final MarketPriceService marketPriceService;

    /**
     * 刷新当前用户全部持有中库存饰品的 CSQAQ 最新市价。
     * <p>
     * 适用场景：用户在「库存估值」或「浮盈统计」页面点击「刷新价格」，
     * 主动拉取 CSQAQ 行情并更新本地缓存的当前价格与浮盈数据。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>从 {@code UserContext} 获取当前用户 ID；</li>
     *   <li>查询该用户所有未售出且已绑定 {@code goodId} 的库存记录；</li>
     *   <li>按 goodId 批量拉取 CSQAQ 市价，写入与饰品监控共用的 10 分钟缓存；</li>
     *   <li>返回成功条数、价格更新时间，以及已拼好 currentPrice 的库存分组列表。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅刷新本人库存价格。
     * 日志：无操作日志注解。
     * </p>
     * @return 统一响应 {@link Result}，{@code data} 为 {@code Map<String, Object>}，
     *         包含 refreshedCount、priceUpdatedAt 与 groups（已拼市价的库存分组列表）
     */

    @Operation(summary = "刷新当前用户全部持有中库存饰品的 CSQAQ 最新市价")
    @PostMapping("/refresh")

    public Result<Map<String, Object>> refresh() {

        return Result.success(marketPriceService.refreshInventoryPrices(UserContext.getUserId()));

    }

    /**
     * 按饰品目录聚合查询当前用户的持有中库存，附带市价与浮盈汇总。
     * <p>
     * 适用场景：「分组库存」页面，将同一 {@code goodId} 的多件饰品合并展示为一行，
     * 显示持有数量、平均购入价、当前市价、合计浮盈/浮亏，并可展开查看单品明细。
     * 支持按名称和分类筛选。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>从 {@code UserContext} 获取当前用户 ID；</li>
     *   <li>按筛选条件查询未售出库存；</li>
     *   <li>按 {@code goodId} 读取与饰品监控共用的 10 分钟市价缓存，未命中则回源后拼接当前价；</li>
     *   <li>按 {@code goodId} 分组聚合数量、购入价、当前市价；</li>
     *   <li>计算每组的总浮盈（当前市值 − 总购入成本）；</li>
     *   <li>附带组内单品 {@link com.csgo.trading.vo.trade.ItemVO} 明细列表。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅返回本人库存分组数据。
     * 日志：无操作日志注解（只读查询）。
     * </p>
     * @param itemName     饰品名称关键字，可选，模糊匹配；为 null 或空串时不按名称过滤
     * @param categoryL1Id 一级分类 ID 筛选，可选
     * @param categoryL2Id 二级分类 ID 筛选，可选
     * @return 统一响应 {@link Result}，{@code data} 为 {@link InventoryGroupVO} 列表，
     *         每组包含 {@code goodId}、{@code itemName}、{@code imageUrl}、
     *         {@code count}（持有数量）、{@code avgPurchasePrice}（平均购入价）、
     *         {@code currentPrice}（当前市价）、{@code totalUnrealizedPnl}（合计浮盈）、
     *         {@code priceUpdatedAt}（价格更新时间）及 {@code items}（单品明细列表）
     */

    @Operation(summary = "按饰品目录聚合查询当前用户的持有中库存，附带市价与浮盈汇总")
    @GetMapping("/inventory/grouped")

    public Result<List<InventoryGroupVO>> groupedInventory(

            @Parameter(description = "饰品名称关键字，可选，模糊匹配；为 null 或空串时不按名称过滤") @RequestParam(required = false) String itemName,

            @Parameter(description = "逗号分隔的分类 ID，命中自身或下级") @RequestParam(required = false) String categoryIds,

            @Parameter(description = "为 true 时包含未关联任何分类的饰品") @RequestParam(required = false) Boolean uncategorized) {

        return Result.success(marketPriceService.getGroupedInventory(UserContext.getUserId(), itemName, categoryIds, uncategorized));

    }

}

