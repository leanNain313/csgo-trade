package com.csgo.trading.controller.item;

import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.config.properties.CatalogProperties;
import com.csgo.trading.constant.PermissionCodes;
import com.csgo.trading.service.item.MarketItemService;
import com.csgo.trading.vo.item.MarketItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * CSQAQ 饰品目录管理接口控制器。
 * <p>
 * 管理从 CSQAQ 外部 API 或本地文件同步的饰品目录数据，提供名称搜索建议、分页浏览、
 * 分类调整、启用状态控制，以及目录导入与远程同步等能力。
 * 所有接口统一挂载在 {@code /api/market-item} 路径下。
 * </p>
 * <p>
 * 权限说明：搜索建议接口对所有已登录用户开放（用于购入时的饰品联想）；
 * 分页查询、分类/状态修改、导入与同步等管理操作需方法级 {@link RequireAdmin} 权限。
 * 本控制器未使用 {@code @OperationLog} 或 {@code @AuthLog}。
 * </p>
 */
@Tag(name = "饰品目录", description = "目录联想、分页、分类状态与导入")
@RestController
@RequestMapping("/api/market-item")
@RequiredArgsConstructor
@CrossOrigin
public class MarketItemController {

    private final MarketItemService marketItemService;
    private final CatalogProperties catalogProperties;

    /**
     * 根据关键字联想搜索饰品目录，用于购入表单自动补全。
     * <p>
     * 适用场景：用户在购入页面输入饰品名称时，实时展示匹配的 CSQAQ 目录条目，
     * 可进一步按二级分类缩小范围。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>对 {@code keyword} 进行模糊匹配（优先查本地缓存）；</li>
     *   <li>若传入 {@code categoryL2Id}，则仅返回该二级分类下的匹配结果；</li>
     *   <li>按 {@code limit} 截断返回条数。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：无 {@link RequireAdmin}，普通登录用户可访问。日志：无操作日志注解。
     * </p>
     * @param keyword      搜索关键字，可选；为空时返回热门或默认列表（由服务层策略决定）
     * @param categoryL2Id 二级分类 ID 筛选条件，可选；为 null 时不限分类
     * @param limit        最大返回条数，默认 20，防止联想列表过长
     * @return 统一响应 {@link Result}，{@code data} 为 {@link MarketItemVO} 列表，
     *         每项包含 goodId、name、marketHashName、imageUrl、分类名、wearLevel、status 等字段
     */
    @Operation(summary = "根据关键字联想搜索饰品目录，用于购入表单自动补全")
    @GetMapping("/suggest")
    public Result<List<MarketItemVO>> suggest(
            @Parameter(description = "搜索关键字，可选；为空时返回热门或默认列表（由服务层策略决定）") @RequestParam(required = false) String keyword,
            @Parameter(description = "逗号分隔的分类 ID，命中自身或下级；为空则不限分类") @RequestParam(required = false) String categoryIds,
            @Parameter(description = "最大返回条数，默认 20，防止联想列表过长") @RequestParam(defaultValue = "20") int limit) {
        return Result.success(marketItemService.suggest(keyword, categoryIds, limit));
    }

    /**
     * 分页查询饰品目录，支持多维度筛选（管理员后台使用）。
     * <p>
     * 适用场景：管理后台「饰品目录」页面的表格浏览，按名称、一级/二级分类、
     * 启用状态等条件过滤并分页展示全部目录条目。
     * </p>
     * <p>
     * 处理流程：解析分页与筛选条件 → 数据库查询 → 转换为 {@link MarketItemVO} 并封装 {@link PageResult}。
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}，仅管理员可调用。日志：无操作日志注解。
     * </p>
     * @param current      当前页码，从 1 开始，默认 1
     * @param size         每页条数，默认 20
     * @param keyword      饰品名称关键字，可选，模糊匹配
     * @param categoryL1Id 一级分类 ID 筛选，可选
     * @param categoryL2Id 二级分类 ID 筛选，可选
     * @param status       启用状态筛选，可选；1 表示启用、0 表示禁用
     * @return 统一响应，{@code data} 为含 total、current、size、records 的分页结果
     */
    @Operation(summary = "分页查询饰品目录，支持多维度筛选（管理员后台使用）")
    @GetMapping("/page")
    @RequirePermission(PermissionCodes.CATALOG_ITEM)
    public Result<PageResult<MarketItemVO>> page(
            @Parameter(description = "当前页码，从 1 开始，默认 1") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数，默认 20") @RequestParam(defaultValue = "20") Long size,
            @Parameter(description = "饰品名称关键字，可选，模糊匹配") @RequestParam(required = false) String keyword,
            @Parameter(description = "逗号分隔的分类 ID，命中自身或下级") @RequestParam(required = false) String categoryIds,
            @Parameter(description = "启用状态筛选，可选；1 表示启用、0 表示禁用") @RequestParam(required = false) Integer status) {
        return Result.success(marketItemService.page(current, size, keyword, categoryIds, status));
    }

    /**
     * 更新指定饰品目录条目的一级与二级分类归属。
     * <p>
     * 适用场景：管理员纠正自动同步或导入时分类归类错误，手动将饰品移动到正确分类节点。
     * 处理流程：校验 ID 与分类层级 → 更新记录 → 刷新目录缓存。
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}。日志：无操作日志注解。
     * </p>
     * @param id           饰品目录主键 ID，路径变量，不可为空
     * @param categoryL1Id 新的一级分类 ID，不可为空
     * @param categoryL2Id 新的二级分类 ID，不可为空，且须为 categoryL1Id 的子分类
     * @return 空成功响应
     */
    @Operation(summary = "更新指定饰品目录条目的一级与二级分类归属")
    @PutMapping("/{id}/category")
    @RequirePermission(PermissionCodes.CATALOG_ITEM)
    public Result<Void> updateCategory(@Parameter(description = "饰品目录主键 ID，路径变量，不可为空") @PathVariable Long id,
                                       @Parameter(description = "新的一级分类 ID，不可为空") @RequestParam Long categoryL1Id,
                                       @Parameter(description = "新的二级分类 ID，不可为空，且须为 categoryL1Id 的子分类") @RequestParam Long categoryL2Id) {
        marketItemService.updateCategory(id, categoryL1Id, categoryL2Id);
        return Result.success();
    }

    /**
     * 更新指定饰品目录条目的启用/禁用状态。
     * <p>
     * 适用场景：屏蔽已下架、重复或无效目录条目，使其不出现在用户搜索建议中，但不物理删除。
     * 处理流程：定位记录 → 更新 status → 刷新目录缓存。
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}。日志：无操作日志注解。
     * </p>
     * @param id     饰品目录主键 ID，不可为空
     * @param status 目标状态；1 启用，0 禁用
     * @return 空成功响应
     */
    @Operation(summary = "更新指定饰品目录条目的启用/禁用状态")
    @PutMapping("/{id}/status")
    @RequirePermission(PermissionCodes.CATALOG_ITEM)
    public Result<Void> updateStatus(@Parameter(description = "饰品目录主键 ID，不可为空") @PathVariable Long id, @Parameter(description = "目标状态；1 启用，0 禁用") @RequestParam Integer status) {
        marketItemService.updateStatus(id, status);
        return Result.success();
    }

    /**
     * 从本地 JSON/数据文件批量导入饰品目录。
     * <p>
     * 适用场景：离线环境、CSQAQ API 不可用时，或由管理员指定路径覆盖/补充目录。
     * 未传 {@code filePath} 时使用 {@link CatalogProperties#getImportPath()} 默认路径。
     * </p>
     * <p>
     * 处理流程：解析路径 → 读取文件 → 批量 upsert → 返回新增/更新/跳过/错误等统计。
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}。日志：无操作日志注解。
     * </p>
     * @param filePath 导入文件路径，可选
     * @return 导入统计 Map（总数、成功数、失败数等）
     */
    @Operation(summary = "从本地 JSON/数据文件批量导入饰品目录")
    @PostMapping("/import")
    @RequirePermission(PermissionCodes.CATALOG_ITEM)
    public Result<Map<String, Object>> importCatalog(@Parameter(description = "导入文件路径，可选") @RequestParam(required = false) String filePath) {
        String path = filePath != null ? filePath : catalogProperties.getImportPath();
        return Result.success(marketItemService.importFromFile(path));
    }

    /**
     * 从 CSQAQ 外部 API 全量或增量同步饰品目录。
     * <p>
     * 适用场景：管理员手动触发，拉取 CSQAQ 最新饰品列表、图片 URL、marketHashName 等元数据。
     * 处理流程：调用 CSQAQ API → 与本地比对 upsert → 刷新缓存 → 返回同步统计。
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}。日志：无操作日志注解。
     * </p>
     * @return 同步统计 Map（总数、新增数、更新数、耗时、错误信息等）
     */
    @Operation(summary = "从 CSQAQ 外部 API 全量或增量同步饰品目录")
    @PostMapping("/sync")
    @RequirePermission(PermissionCodes.CATALOG_ITEM)
    public Result<Map<String, Object>> syncFromApi() {
        return Result.success(marketItemService.syncFromApi());
    }
}
