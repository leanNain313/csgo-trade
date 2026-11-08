package com.csgo.trading.controller.market;

import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.common.Result;
import com.csgo.trading.constant.PermissionCodes;
import com.csgo.trading.dto.market.BroadMarketKlineSyncDTO;
import com.csgo.trading.service.market.BroadMarketService;
import com.csgo.trading.vo.market.BroadMarketDataStatusVO;
import com.csgo.trading.vo.market.BroadMarketKlineWindowVO;
import com.csgo.trading.vo.market.BroadMarketOverviewVO;
import com.csgo.trading.vo.market.BroadMarketRefreshVO;
import com.csgo.trading.vo.market.BroadMarketTurnoverVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 大盘行情查询与同步接口控制器。
 * <p>
 * 提供 CSQAQ 饰品指数概览、K 线、每日成交额、同步状态查询，以及管理员触发的差量刷新。
 * 所有接口统一挂载在 {@code /api/broad-market} 路径下。
 * </p>
 * <p>
 * 权限说明：查询类接口需登录（其中 GET {@code /index} 由登录拦截器放行，供宣传页匿名访问）；
 * {@code /refresh} 需管理员并标注 {@link RequireAdmin}。
 * </p>
 */
@Tag(name = "大盘行情", description = "指数概览、K 线、成交额与同步")
@RestController
@RequestMapping("/api/broad-market")
@RequiredArgsConstructor
@CrossOrigin
public class BroadMarketController {

    private final BroadMarketService broadMarketService;

    /**
     * 获取大盘最新概览（SteamDT 成交指标 + CSQAQ 饰品指数）。
     * <p>
     * 适用场景：大盘行情页顶部卡片、宣传页「大盘实况」区块。
     * </p>
     * <p>
     * 处理流程：委托 {@link BroadMarketService#getOverview()} 聚合快照、昨日对比与指数缓存。
     * </p>
     * <p>
     * 权限要求：登录拦截器对 GET {@code /index} 放行，供宣传页匿名访问；已登录用户亦可调用。无 {@code @AuthLog}。
     * </p>
     * @return 统一响应 {@link Result}，{@code data} 为 {@link BroadMarketOverviewVO}
     */
    @Operation(summary = "获取大盘最新概览（SteamDT 成交指标 + CSQAQ 饰品指数）")
    @GetMapping("/index")
    public Result<BroadMarketOverviewVO> index() {
        return Result.success(broadMarketService.getOverview());
    }

    /**
     * 查询指定来源与周期的大盘 K 线窗口。
     * <p>
     * 适用场景：大盘行情页蜡烛图。CSQAQ 周期为 {@code 1hour}/{@code 4hour}/{@code 1day}/{@code 7day}；
     * SteamDT 周期为 {@code 1hour}/{@code 1day}/{@code 1week}。
     * </p>
     * @param indexId 指数 ID，可空时由服务层使用配置默认值；SteamDT 忽略
     * @param source 数据来源，默认 {@code CSQAQ}，可选 {@code STEAMDT}
     * @param period K 线周期，默认 {@code 1day}
     * @param limit 单次窗口条数，可空则用配置默认
     * @param beforeMs 向更早翻页时的上界毫秒（不含），首次加载不传
     * @return 统一响应，{@code data} 为 {@link BroadMarketKlineWindowVO}
     */
    @Operation(summary = "查询指定来源与周期的大盘 K 线窗口")
    @GetMapping("/kline")
    public Result<BroadMarketKlineWindowVO> kline(
            @Parameter(description = "指数 ID，可空时由服务层使用配置默认值；SteamDT 忽略") @RequestParam(required = false) Long indexId,
            @Parameter(description = "数据来源，默认 CSQAQ，可选 STEAMDT") @RequestParam(defaultValue = "CSQAQ") String source,
            @Parameter(description = "K 线周期，默认 1day") @RequestParam(defaultValue = "1day") String period,
            @Parameter(description = "单次窗口条数，可空则用配置默认") @RequestParam(required = false) Integer limit,
            @Parameter(description = "向更早翻页时的上界毫秒（不含），首次加载不传") @RequestParam(required = false) Long beforeMs) {
        return Result.success(broadMarketService.getKline(indexId, source, period, limit, beforeMs));
    }

    /**
     * 按日期闭区间同步 SteamDT 大盘 K 线。
     * <p>
     * 适用场景：管理员在行情页补某一段时 K、日 K 或周 K。
     * </p>
     * <p>
     * 权限要求：管理员。
     * </p>
     * @param request 周期与起止日期
     * @return 统一响应，{@code data} 为同步摘要
     */
    @Operation(summary = "按日期闭区间同步 SteamDT 大盘 K 线")
    @PostMapping("/kline/sync")
    @RequirePermission(PermissionCodes.MARKET_REFRESH)
    public Result<BroadMarketRefreshVO> syncKline(@Valid @RequestBody BroadMarketKlineSyncDTO request) {
        return Result.success(broadMarketService.syncSteamDtKline(
                request.getPeriod(), request.getStartDate(), request.getEndDate()));
    }

    /**
     * 按日期区间查询每日成交额汇总。
     * <p>
     * 适用场景：大盘页成交额折线图。
     * </p>
     * @param startDate 起始日期（含），可空
     * @param endDate   结束日期（含），可空
     * @return 统一响应，{@code data} 为 {@link BroadMarketTurnoverVO} 列表
     */
    @Operation(summary = "按日期区间查询每日成交额汇总")
    @GetMapping("/turnover")
    public Result<List<BroadMarketTurnoverVO>> turnover(
            @Parameter(description = "起始日期（含），可空") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "结束日期（含），可空") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.success(broadMarketService.getTurnover(startDate, endDate));
    }

    /**
     * 查询各数据源/数据集最近同步状态。
     * <p>
     * 适用场景：大盘页顶部「正常/过期」状态条。
     * </p>
     * @return 统一响应，{@code data} 为 {@link BroadMarketDataStatusVO} 列表
     */
    @Operation(summary = "查询各数据源/数据集最近同步状态")
    @GetMapping("/meta")
    public Result<List<BroadMarketDataStatusVO>> meta() {
        return Result.success(broadMarketService.getStatuses());
    }

    /**
     * 手动触发大盘差量刷新（SteamDT 概览 + 各周期 K 线近期窗口）。
     * <p>
     * 适用场景：管理端或大盘页「手动刷新」；空库周期由服务层自动全量 bootstrap。
     * </p>
     * <p>
     * 权限要求：管理员，{@link RequireAdmin}。
     * </p>
     * @return 统一响应，{@code data} 为 {@link BroadMarketRefreshVO} 执行摘要
     */
    @Operation(summary = "手动触发大盘差量刷新（SteamDT 概览 + 各周期 K 线近期窗口）")
    @PostMapping("/refresh")
    @RequirePermission(PermissionCodes.MARKET_REFRESH)
    public Result<BroadMarketRefreshVO> refresh() {
        return Result.success(broadMarketService.refreshAll());
    }
}
