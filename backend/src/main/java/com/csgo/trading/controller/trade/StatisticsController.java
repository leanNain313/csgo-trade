package com.csgo.trading.controller.trade;

import com.csgo.trading.common.Result;
import com.csgo.trading.service.trade.StatisticsService;
import com.csgo.trading.vo.trade.ChartDataVO;
import com.csgo.trading.vo.trade.StatisticsVO;
import com.csgo.trading.vo.trade.UnrealizedCalendarVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 交易数据统计与日历视图接口控制器。
 * <p>
 * 面向当前登录用户提供投资组合概览（总购入、总卖出、总盈亏、库存估值等）、
 * 已实现盈亏日历（按日汇总）及未实现浮盈日历（按日快照）等统计分析能力。
 * 所有接口统一挂载在 {@code /api/statistics} 路径下。
 * </p>
 * <p>
 * 权限说明：所有接口均要求用户已登录，统计数据仅涵盖当前用户本人的交易与库存。
 * 无 {@link com.csgo.trading.annotation.RequireAdmin} 限制，
 * 也未使用 {@code @OperationLog} 或 {@code @AuthLog}（只读查询）。
 * </p>
 */
@Tag(name = "交易统计", description = "盈亏概览、图表与浮盈日历")
@RestController
@RequestMapping("/api/statistics")
@RequiredArgsConstructor
@CrossOrigin
public class StatisticsController {

    private final StatisticsService statisticsService;

    /**
     * 获取当前用户的交易统计概览及图表数据。
     * <p>
     * 适用场景：首页或「数据统计」仪表盘，展示总投资回报、库存当前估值，
     * 以及购入/卖出/盈亏的时间序列折线图和按饰品类型的盈亏饼图。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>解析可选的日期范围筛选参数；</li>
     *   <li>汇总当前用户在指定区间内的购入总额、卖出总额、已实现盈亏及盈亏率；</li>
     *   <li>计算持有中库存的当前估值；</li>
     *   <li>生成购入/卖出/盈亏折线图数据及按类型盈亏饼图数据；</li>
     *   <li>优先从缓存读取（由服务层负责），缓存未命中时实时计算。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅统计本人数据。
     * 日志：无操作日志注解。
     * </p>
     * @param startDate 统计起始日期，可选，格式 {@code yyyy-MM-dd}；为 null 时从首笔交易起算
     * @param endDate   统计截止日期，可选，格式 {@code yyyy-MM-dd}；为 null 时截至当前日期
     * @return 统一响应 {@link Result}，{@code data} 为 {@link StatisticsVO}，包含
     *         {@code totalPurchase}（总购入金额）、{@code totalSell}（总卖出金额）、
     *         {@code totalProfit}（总已实现盈亏）、{@code totalProfitRate}（总盈亏率）、
     *         {@code inventoryValue}（当前库存估值）、{@code purchaseChart}（购入折线）、
     *         {@code sellChart}（卖出折线）、{@code profitChart}（盈亏折线）、
     *         {@code profitByType}（按类型盈亏饼图，元素为 date+value 或 name+value 结构）
     */
    @Operation(summary = "获取当前用户的交易统计概览及图表数据")
    @GetMapping
    public Result<StatisticsVO> getStatistics(
            @Parameter(description = "统计起始日期，可选，格式 yyyy-MM-dd；为 null 时从首笔交易起算") @RequestParam(required = false) String startDate,
            @Parameter(description = "统计截止日期，可选，格式 yyyy-MM-dd；为 null 时截至当前日期") @RequestParam(required = false) String endDate) {
        return Result.success(statisticsService.getStatistics(startDate, endDate));
    }

    /**
     * 获取指定年份的已实现盈亏日历数据（按日汇总）。
     * <p>
     * 适用场景：「盈亏日历」热力图或柱状图，展示用户每天卖出饰品所产生的已实现盈亏金额，
     * 便于回顾交易节奏与盈利分布。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>若未传入 {@code year}，默认取当前自然年；</li>
     *   <li>从盈亏日历缓存（{@code DailyProfitCacheService}）或数据库按日聚合已实现盈亏；</li>
     *   <li>返回该年每日的盈亏金额列表（无交易的日期 value 为 0 或省略，由服务层决定）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅统计本人数据。
     * 日志：无操作日志注解。
     * </p>
     * @param year 查询年份，可选，格式 {@code yyyy}（如 {@code "2025"}）；
     *             为 null 或空串时自动使用当前年份
     * @return 统一响应 {@link Result}，{@code data} 为 {@link ChartDataVO} 列表，
     *         每项包含 {@code date}（日期，格式 {@code yyyy-MM-dd}）和
     *         {@code value}（当日已实现盈亏金额，正为盈利、负为亏损）
     */
    @Operation(summary = "获取指定年份的已实现盈亏日历数据（按日汇总）")
    @GetMapping("/profit-calendar")
    public Result<List<ChartDataVO>> getProfitCalendar(@Parameter(description = "查询年份，可选，格式 yyyy（如 \"2025\"）； 为 null 或空串时自动使用当前年份") @RequestParam(required = false) String year) {
        if (year == null || year.isBlank()) {
            year = String.valueOf(LocalDate.now().getYear());
        }
        return Result.success(statisticsService.getProfitCalendar(year));
    }

    /**
     * 获取指定年份的未实现浮盈日历数据（按日快照）。
     * <p>
     * 适用场景：「浮盈日历」视图，展示用户持有中库存在每个自然日的浮盈/浮亏快照，
     * 包含当日最高/最低浮盈及是否已结算（当日是否仍有持仓变动）等辅助信息。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>若未传入 {@code year}，默认取当前自然年；</li>
     *   <li>从浮盈日历缓存（{@code UnrealizedDailyCacheService}）读取每日快照；</li>
     *   <li>返回该年每日的浮盈汇总及极值信息。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户，仅统计本人数据。
     * 日志：无操作日志注解。
     * </p>
     * @param year 查询年份，可选，格式 {@code yyyy}；为 null 或空串时自动使用当前年份
     * @return 统一响应 {@link Result}，{@code data} 为 {@link UnrealizedCalendarVO} 列表，
     *         每项包含 {@code date}（日期）、{@code value}（当日收盘浮盈总额）、
     *         {@code maxPnl}（当日最高浮盈）、{@code minPnl}（当日最低浮盈）、
     *         {@code settled}（当日数据是否已结算/完整）
     */
    @Operation(summary = "获取指定年份的未实现浮盈日历数据（按日快照）")
    @GetMapping("/unrealized-calendar")
    public Result<List<UnrealizedCalendarVO>> getUnrealizedCalendar(@Parameter(description = "查询年份，可选，格式 yyyy；为 null 或空串时自动使用当前年份") @RequestParam(required = false) String year) {
        if (year == null || year.isBlank()) {
            year = String.valueOf(LocalDate.now().getYear());
        }
        return Result.success(statisticsService.getUnrealizedCalendar(year));
    }
}
