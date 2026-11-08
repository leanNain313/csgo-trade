package com.csgo.trading.controller.monitor;

import com.csgo.trading.annotation.OperationLog;
import com.csgo.trading.common.Result;
import com.csgo.trading.dto.monitor.PlatformWatchManualSyncDTO;
import com.csgo.trading.dto.monitor.PlatformWatchSaveDTO;
import com.csgo.trading.dto.monitor.PlatformWatchSyncDTO;
import com.csgo.trading.service.market.ItemKlineService;
import com.csgo.trading.service.monitor.ItemMonitorService;
import com.csgo.trading.vo.monitor.PlatformWatchItemVO;
import com.csgo.trading.vo.monitor.PlatformWatchManualSyncVO;
import com.csgo.trading.vo.monitor.PlatformWatchUserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.constant.PermissionCodes;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 平台饰品关注列表。只对管理员开放。
 * 列表是全部用户关注按 good_id 去重的结果，管理员也可以把目录饰品加入平台自己的关注。
 * 取消平台关注只删平台记录，不删除 K 线。
 */
@Tag(name = "平台饰品关注", description = "关注列表、差量全量同步与手动导入")
@RestController
@RequestMapping("/api/admin/item-watch")
@RequiredArgsConstructor
@RequirePermission(PermissionCodes.MONITOR_PLATFORM)
public class PlatformWatchController {

    private final ItemKlineService itemKlineService;
    private final ItemMonitorService itemMonitorService;

    /**
     * 关注饰品列表，可按用户、名称和分类筛选。
     * @param userId 关注用户
     * @param keyword 中文名或英文名
     * @param categoryIds 逗号分隔的分类 ID，命中自身或下级
     * @return 去重后的饰品
     */
    @Operation(summary = "关注饰品列表，可按用户、名称和分类筛选")
    @GetMapping
    public Result<List<PlatformWatchItemVO>> list(@Parameter(description = "用户 ID，空则不按用户过滤") @RequestParam(required = false) Long userId,
                                                   @Parameter(description = "关键字") @RequestParam(required = false) String keyword,
                                                   @Parameter(description = "逗号分隔的分类 ID，命中自身或下级") @RequestParam(required = false) String categoryIds) {
        return Result.success(itemKlineService.listPlatformWatch(userId, keyword, categoryIds));
    }

    /**
     * 筛选用的关注用户。
     * @return 用户列表
     */
    @Operation(summary = "筛选用的关注用户")
    @GetMapping("/users")
    public Result<List<PlatformWatchUserVO>> users() {
        return Result.success(itemKlineService.listWatchUsers());
    }

    /**
     * 对勾选饰品做 K 线差量同步。空列表直接拒绝，不会扩大到全部关注饰品。
     * @param dto 勾选的 goodIds
     * @return 入队条数
     */
    @Operation(summary = "对勾选饰品做 K 线差量同步")
    @PostMapping("/sync-delta")
    public Result<Map<String, Integer>> syncDelta(@Valid @RequestBody PlatformWatchSyncDTO dto) {
        return Result.success(Map.of("queued", itemKlineService.enqueueDelta(dto.getGoodIds())));
    }

    /**
     * 对勾选饰品做 K 线全量同步。空列表直接拒绝，不会扩大到全部关注饰品。
     * @param dto 勾选的 goodIds
     * @return 入队条数
     */
    @Operation(summary = "对勾选饰品做 K 线全量同步")
    @PostMapping("/sync-full")
    public Result<Map<String, Integer>> syncFull(@Valid @RequestBody PlatformWatchSyncDTO dto) {
        return Result.success(Map.of("queued", itemKlineService.enqueueFull(dto.getGoodIds())));
    }

    /**
     * 手动导入当前饰品的小时、日或周 K 线。数据来自粘贴或上传的 JSON，不入爬取队列。
     * @param dto 饰品、周期和 JSON 文本
     * @return 写入条数
     */
    @Operation(summary = "手动导入当前饰品的小时、日或周 K 线")
    @PostMapping("/sync-manual")
    public Result<PlatformWatchManualSyncVO> syncManual(@Valid @RequestBody PlatformWatchManualSyncDTO dto) {
        return Result.success(itemKlineService.importManual(dto.getGoodId(), dto.getPeriod(), dto.getPayload()));
    }

    /**
     * 把一件目录饰品加入平台关注。
     * <p>
     * 已有时 K 的饰品只入队差量，没有时 K 才全量。权限：管理员。
     * </p>
     * @param dto 饰品 goodId
     * @return 空成功响应
     */
    @Operation(summary = "把一件目录饰品加入平台关注")
    @PostMapping("/items")
    @OperationLog(value = "平台饰品关注", description = "加入平台监控")
    public Result<Void> addItem(@Valid @RequestBody PlatformWatchSaveDTO dto) {
        itemMonitorService.addPlatform(dto.getGoodId());
        return Result.success();
    }

    /**
     * 取消平台对一件饰品的关注。用户关注和 K 线都保留。
     * @param goodId 饰品 good_id
     * @return 空成功响应
     */
    @Operation(summary = "取消平台对一件饰品的关注")
    @DeleteMapping("/items/{goodId}")
    @OperationLog(value = "平台饰品关注", description = "移除平台监控")
    public Result<Void> removeItem(@Parameter(description = "饰品 good_id") @PathVariable Integer goodId) {
        itemMonitorService.removePlatform(goodId);
        return Result.success();
    }
}
