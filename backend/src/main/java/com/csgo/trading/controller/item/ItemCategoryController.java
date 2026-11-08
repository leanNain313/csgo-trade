package com.csgo.trading.controller.item;

import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.constant.PermissionCodes;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.dto.item.CategoryMergeDTO;

import com.csgo.trading.service.item.ItemCategoryService;

import com.csgo.trading.vo.item.ItemCategoryVO;
import com.csgo.trading.vo.item.MarketItemVO;

import lombok.RequiredArgsConstructor;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 饰品分类管理接口控制器。
 * <p>
 * 提供 CSGO 饰品两级分类体系的查询与维护能力，支撑前端分类树展示、购入/筛选时的分类选择，
 * 以及管理员对分类结构的增删改。所有接口统一挂载在 {@code /api/item-category} 路径下。
 * </p>
 * <p>
 * 权限说明：查询类接口（树形列表、二级列表）对所有已登录用户开放；
 * 写操作（新增、修改、删除）需方法级 {@link RequireAdmin} 管理员权限。
 * 本控制器未使用 {@code @OperationLog} 或 {@code @AuthLog}。
 * </p>
 */

@Tag(name = "饰品分类", description = "两级分类树维护")
@RestController
@RequestMapping("/api/item-category")
@RequiredArgsConstructor
@CrossOrigin
public class ItemCategoryController {

    private final ItemCategoryService itemCategoryService;

    /**
     * 获取完整的饰品分类树（一级分类及其下属二级分类）。
     * <p>
     * 适用场景：前端分类导航、购入表单中的分类级联选择器、库存筛选面板的分类树展示。
     * 返回嵌套结构，一级节点通过 {@code children} 字段承载二级子节点。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>调用 {@link ItemCategoryService#getTree()} 从缓存或数据库加载全部分类；</li>
     *   <li>按 {@code sortOrder} 排序后组装为父子嵌套的 VO 树；</li>
     *   <li>返回完整树形列表。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：无 {@link RequireAdmin}，普通登录用户可访问。
     * 日志：无操作日志注解。
     * </p>
     * @return 统一响应 {@link Result}，{@code data} 为 {@link ItemCategoryVO} 列表（仅含一级节点），
     *         每个节点包含 {@code id}、{@code categoryName}、{@code level}、{@code sortOrder}、
     *         {@code legacyItemTypeId} 及嵌套的 {@code children}（二级分类列表）
     */

    @Operation(summary = "获取完整的饰品分类树（一级分类及其下属二级分类）")
    @GetMapping("/tree")
    public Result<List<ItemCategoryVO>> tree() {
        return Result.success(itemCategoryService.getTree());
    }

    /**
     * 查询二级分类列表，可按一级分类父 ID 过滤。
     * <p>
     * 适用场景：用户已选定一级分类后，加载其下的二级分类选项；
     * 或不传父 ID 时获取全部二级分类（用于平铺展示或管理后台批量操作）。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>若传入 {@code parentId}，则仅查询该一级分类下的二级子分类；</li>
     *   <li>若未传入，则返回系统中所有二级分类；</li>
     *   <li>按排序字段排列后返回平铺列表（不含 children 嵌套）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：无 {@link RequireAdmin}，普通登录用户可访问。
     * 日志：无操作日志注解。
     * </p>
     * @param parentId 一级分类 ID，可选。传入时仅返回该父节点下的二级分类；
     *                 为 null 时返回全部二级分类
     * @return 统一响应 {@link Result}，{@code data} 为 {@link ItemCategoryVO} 平铺列表，
     *         每项 {@code level} 恒为 2，包含 {@code id}、{@code parentId}、
     *         {@code categoryName}、{@code sortOrder}、{@code legacyItemTypeId}
     */

    @Operation(summary = "查询二级分类列表，可按一级分类父 ID 过滤")
    @GetMapping("/level2")
    public Result<List<ItemCategoryVO>> level2(@Parameter(description = "一级分类 ID，可选") @RequestParam(required = false) Long parentId) {
        return Result.success(itemCategoryService.listLevel2(parentId));
    }

    /**
     * 新增一条饰品分类记录。
     * <p>
     * 适用场景：管理员在后台维护分类体系，添加新的一级或二级分类节点。
     * 请求体中须指定 {@code level} 与 {@code parentId}（二级分类时 parentId 为所属一级分类 ID）。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验分类名称、层级、父 ID 等业务规则；</li>
     *   <li>持久化新分类记录；</li>
     *   <li>刷新相关分类缓存（由服务层负责）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}，仅管理员可调用。
     * 日志：无 {@code @OperationLog} 注解。
     * </p>
     * @param vo 分类信息请求体，须包含 {@code categoryName}（分类名称）、{@code level}（1 或 2）、
     *           二级分类时须含 {@code parentId}；可选 {@code sortOrder}（排序权重）、
     *           {@code legacyItemTypeId}（关联旧版饰品类型 ID，用于数据迁移兼容）
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "新增一条饰品分类记录")
    @PostMapping
    @RequirePermission(PermissionCodes.CATALOG_CATEGORY)
    public Result<Void> save(@RequestBody ItemCategoryVO vo) {
        itemCategoryService.save(vo);
        return Result.success();
    }

    /**
     * 更新已有饰品分类记录。
     * <p>
     * 适用场景：管理员修改分类名称、排序权重，或调整分类与旧版类型的映射关系。
     * 不支持通过本接口变更分类层级或父节点（须删除后重建）。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>根据 {@code vo.id} 定位已有分类；</li>
     *   <li>校验并更新可修改字段；</li>
     *   <li>刷新分类缓存。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}，仅管理员可调用。
     * 日志：无 {@code @OperationLog} 注解。
     * </p>
     * @param vo 分类更新请求体，{@code id} 必填且须指向已存在的分类记录；
     *           可更新 {@code categoryName}、{@code sortOrder}、{@code legacyItemTypeId} 等字段
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "更新已有饰品分类记录")
    @PutMapping

    @RequirePermission(PermissionCodes.CATALOG_CATEGORY)

    public Result<Void> update(@RequestBody ItemCategoryVO vo) {

        itemCategoryService.update(vo);

        return Result.success();

    }

    /**
     * 删除指定饰品分类记录。
     * <p>
     * 适用场景：管理员清理无用或重复的分类节点。
     * 若分类下仍有关联的饰品目录或库存记录，服务层将拒绝删除并返回业务异常。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>根据 ID 查询分类及其子节点；</li>
     *   <li>校验是否存在关联数据；</li>
     *   <li>执行软删除或硬删除（由服务层策略决定）；</li>
     *   <li>刷新分类缓存。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}，仅管理员可调用。
     * 日志：无 {@code @OperationLog} 注解。
     * </p>
     * @param id 待删除分类的主键 ID，路径变量，不可为空，须为已存在的分类记录
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "删除指定饰品分类记录")
    @DeleteMapping("/{id}")

    @RequirePermission(PermissionCodes.CATALOG_CATEGORY)

    public Result<Void> delete(@Parameter(description = "待删除分类的主键 ID，路径变量，不可为空，须为已存在的分类记录") @PathVariable Long id) {

        itemCategoryService.delete(id);

        return Result.success();

    }

    /**
     * 分页查询分类列表，带上级名称和已关联饰品数。
     * 供分类管理页搜索和翻页。写操作仍走新增、修改接口。
     * @param current 页码，默认 1
     * @param size 每页条数，默认 20
     * @param keyword 分类名称，可空
     * @return 分页分类视图
     */
    @Operation(summary = "分页查询分类列表")
    @GetMapping("/page")
    @RequirePermission(PermissionCodes.CATALOG_CATEGORY)
    public Result<PageResult<ItemCategoryVO>> page(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "20") Long size,
            @Parameter(description = "分类名称关键字") @RequestParam(required = false) String keyword) {
        return Result.success(itemCategoryService.page(current, size, keyword));
    }

    /**
     * 某分类下可勾选的目录饰品分页。
     * 每行用 linked 表示当前是否已关联，勾选变更走单独的关联接口。
     * @param id 分类 ID
     * @param current 页码
     * @param size 每页条数
     * @param keyword 饰品名称
     * @param linkedOnly 只看已关联
     * @return 目录饰品分页
     */
    @Operation(summary = "分页查询分类可关联的目录饰品")
    @GetMapping("/{id}/items")
    @RequirePermission(PermissionCodes.CATALOG_CATEGORY)
    public Result<PageResult<MarketItemVO>> items(
            @Parameter(description = "分类 ID") @PathVariable Long id,
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "饰品名称关键字") @RequestParam(required = false) String keyword,
            @Parameter(description = "为 true 时只返回已关联饰品") @RequestParam(required = false) Boolean linkedOnly) {
        return Result.success(itemCategoryService.pageItems(id, current, size, keyword, linkedOnly));
    }

    /**
     * 勾选或取消一条目录饰品与当前分类的关联。
     * 不影响该饰品在其它分类上的关联。
     * @param id 分类 ID
     * @param marketItemId 目录饰品主键
     * @param linked true 关联，false 取消
     * @return 空成功响应
     */
    @Operation(summary = "关联或取消关联目录饰品")
    @PutMapping("/{id}/items/{marketItemId}")
    @RequirePermission(PermissionCodes.CATALOG_CATEGORY)
    public Result<Void> setItemLinked(
            @Parameter(description = "分类 ID") @PathVariable Long id,
            @Parameter(description = "目录饰品主键") @PathVariable Long marketItemId,
            @Parameter(description = "true 关联，false 取消") @RequestParam boolean linked) {
        itemCategoryService.setItemLinked(id, marketItemId, linked);
        return Result.success();
    }

    /**
     * 把另一个分类差量并入当前分类。当前分类是发起方，会被保留。
     * 对方分类中尚未关联过来的饰品会补上，然后删除对方分类。
     * @param id 发起合并的分类，保留
     * @param dto 被并入的分类
     * @return 空成功响应
     */
    @Operation(summary = "差量合并分类，保留发起方")
    @PostMapping("/{id}/merge")
    @RequirePermission(PermissionCodes.CATALOG_CATEGORY)
    public Result<Void> merge(
            @Parameter(description = "发起合并并保留的分类 ID") @PathVariable Long id,
            @Valid @RequestBody CategoryMergeDTO dto) {
        itemCategoryService.merge(id, dto.getAbsorbedId());
        return Result.success();
    }

}

