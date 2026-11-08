package com.csgo.trading.controller.openapi;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.service.openapi.OpenApiEndpointService;
import com.csgo.trading.service.openapi.OpenApiQueryService;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import com.csgo.trading.vo.openapi.OpenApiDocVO;
import com.csgo.trading.vo.openapi.OpenMarketItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 开放平台只读接口。
 * <p>
 * 路径挂在 {@code /api/open}。不走登录 JWT，由 {@link com.csgo.trading.security.OpenApiAuthInterceptor}
 * 按接口表校验开放状态，再校验 {@code X-Open-Token}、该令牌的 IP 白名单，并按该接口的额度做令牌桶限流。
 * 调用会写入审计日志且不保存返回结果。
 * </p>
 */
@Tag(name = "开放平台", description = "大盘 K 线、单品 K 线、饰品目录与接口文档")
@RestController
@RequestMapping("/api/open")
@RequiredArgsConstructor
@CrossOrigin
public class OpenApiController {
    private final OpenApiQueryService openApiQueryService;
    private final OpenApiEndpointService openApiEndpointService;

    /**
     * 按日期闭区间查询已入库的 CSQAQ 大盘 K 线。
     * <p>
     * 适用场景：外部系统拉取指数蜡烛图。不开放 SteamDT，也不接收 source 参数。
     * 权限：开放令牌 + IP 白名单 + 令牌桶。日志由拦截器记录，接口名称为「查询大盘 K 线」。
     * </p>
     * @param startDate 开始日期，yyyy-MM-dd，含当天
     * @param endDate 结束日期，yyyy-MM-dd，含当天
     * @param period K 线类型：1hour、4hour、1day、7day
     * @return K 线点列表
     */
    @Operation(summary = "查询大盘 K 线")
    @GetMapping("/broad-market/kline")
    public Result<List<BroadMarketKlinePointVO>> broadKline(
            @Parameter(description = "开始日期 yyyy-MM-dd") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "结束日期 yyyy-MM-dd") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "K 线类型：1hour、4hour、1day、7day") @RequestParam String period) {
        return Result.success(openApiQueryService.broadKline(startDate, endDate, period));
    }

    /**
     * 按 goodId 和日期闭区间查询单品 K 线。
     * <p>
     * 数据只来自已分表落库的 K 线。目录中不存在的 goodId 会失败。
     * 权限与日志同本控制器，接口名称为「获取单品 K 线」。
     * </p>
     * @param goodId 饰品 good_id
     * @param startDate 开始日期，yyyy-MM-dd
     * @param endDate 结束日期，yyyy-MM-dd
     * @param period K 线类型：1hour、4hour、1day、1week
     * @return K 线点列表
     */
    @Operation(summary = "获取单品 K 线")
    @GetMapping("/item-kline")
    public Result<List<BroadMarketKlinePointVO>> itemKline(
            @Parameter(description = "饰品 good_id") @RequestParam Integer goodId,
            @Parameter(description = "开始日期 yyyy-MM-dd") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "结束日期 yyyy-MM-dd") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "K 线类型：1hour、4hour、1day、1week") @RequestParam String period) {
        return Result.success(openApiQueryService.itemKline(goodId, startDate, endDate, period));
    }

    /**
     * 分页查询启用中的饰品目录。
     * <p>
     * 返回 goodId 及名称、分类、磨损等公开字段，不含用户持仓和成本。
     * 权限与日志同本控制器，接口名称为「获取饰品目录」。
     * </p>
     * @param current 页码，从 1 开始
     * @param size 每页条数，默认 20，最大 100
     * @param keyword 名称关键字，可空
     * @return 分页目录
     */
    @Operation(summary = "获取饰品目录")
    @GetMapping("/market-items")
    public Result<PageResult<OpenMarketItemVO>> marketItems(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数，默认 20，最大 100") @RequestParam(defaultValue = "20") Long size,
            @Parameter(description = "名称关键字，可空") @RequestParam(required = false) String keyword) {
        return Result.success(openApiQueryService.marketItems(current, size, keyword));
    }

    /**
     * 返回当前开放接口的调用文档。
     * <p>
     * 只包含状态为开放的接口，含路径、参数、响应说明和每个令牌的每分钟限流。
     * 权限与日志同本控制器，接口名称为「获取开放接口文档」。本接口关闭后同样不可调用。
     * </p>
     * @return 令牌头名称、鉴权说明和开放接口列表
     */
    @Operation(summary = "获取开放接口文档")
    @GetMapping("/docs")
    public Result<OpenApiDocVO> docs() {
        return Result.success(openApiEndpointService.publishedDocs());
    }
}
