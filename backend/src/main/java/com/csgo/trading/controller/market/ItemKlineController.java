package com.csgo.trading.controller.market;

import com.csgo.trading.common.Result;
import com.csgo.trading.service.market.ItemKlineService;
import com.csgo.trading.vo.market.BroadMarketKlineWindowVO;
import com.csgo.trading.vo.market.ItemKlineTrendVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 饰品 K 线读取接口。数据只来自已落库的分表，不在请求里调用爬取服务。
 */
@Tag(name = "饰品K线", description = "按磨损分表查询饰品 K 线与走势")
@RestController
@RequestMapping("/api/item-kline")
@RequiredArgsConstructor
public class ItemKlineController {

    private final ItemKlineService itemKlineService;

    /**
     * 某饰品最新一段 K 线，供监控页弹窗使用。
     * @param goodId 饰品 good_id
     * @param period 周期，默认日 K
     * @param limit 条数，最大 1000
     * @param before 只取早于该毫秒的数据，供图表向左翻页
     * @return K 线窗口
     */
    @Operation(summary = "某饰品最新一段 K 线，供监控页弹窗使用")
    @GetMapping
    public Result<BroadMarketKlineWindowVO> window(@Parameter(description = "饰品 good_id") @RequestParam Integer goodId,
                                                    @Parameter(description = "K 线周期") @RequestParam(defaultValue = "1day") String period,
                                                    @Parameter(description = "返回条数") @RequestParam(required = false) Integer limit,
                                                    @Parameter(description = "只取早于该毫秒时间戳的数据") @RequestParam(required = false) Long before) {
        return Result.success(itemKlineService.window(goodId, period, limit, before));
    }

    /**
     * 监控列表走势列。可传多个 goodId，结果缓存 5 分钟。
     * @param goodIds 饰品 good_id
     * @return 收盘价序列
     */
    @Operation(summary = "监控列表走势列")
    @GetMapping("/trends")
    public Result<List<ItemKlineTrendVO>> trends(@Parameter(description = "饰品 good_id 列表") @RequestParam List<Integer> goodIds) {
        return Result.success(itemKlineService.trends(goodIds));
    }
}
