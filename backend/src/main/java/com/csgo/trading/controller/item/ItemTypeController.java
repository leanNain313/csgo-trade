package com.csgo.trading.controller.item;

import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.constant.PermissionCodes;

import com.csgo.trading.common.Result;

import com.csgo.trading.entity.item.ItemType;

import com.csgo.trading.service.item.ItemCategoryService;

import com.csgo.trading.service.item.ItemTypeService;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 饰品类型（旧版分类体系）接口控制器。
 * <p>
 * 维护系统早期的饰品类型字典（如步枪、刀具、手套等），并提供与新版两级分类体系的
 * 映射绑定能力，以兼容历史库存与交易数据。所有接口统一挂载在 {@code /api/item-type} 路径下。
 * </p>
 * <p>
 * 权限说明：列表查询对所有已登录用户开放；增删改及分类绑定操作需方法级
 * {@link RequireAdmin} 管理员权限。本控制器未使用 {@code @OperationLog} 或 {@code @AuthLog}。
 * </p>
 */

@Tag(name = "饰品类型", description = "遗留饰品类型维护")
@RestController

@RequestMapping("/api/item-type")

@RequiredArgsConstructor

@CrossOrigin

public class ItemTypeController {

    private final ItemTypeService itemTypeService;

    private final ItemCategoryService itemCategoryService;

    /**
     * 获取全部饰品类型列表。
     * <p>
     * 适用场景：购入/筛选表单中的「饰品类型」下拉选项、历史数据展示时按旧版类型分组。
     * 新业务流程推荐使用 {@link ItemCategoryController} 的两级分类接口，
     * 本接口主要服务于兼容场景。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>调用 {@link ItemTypeService#list()} 查询全部类型记录；</li>
     *   <li>按默认排序返回完整列表。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：无 {@link RequireAdmin}，普通登录用户可访问。
     * 日志：无操作日志注解。
     * </p>
     * @return 统一响应 {@link Result}，{@code data} 为 {@link ItemType} 实体列表，
     *         每项包含 {@code id}、{@code typeName}（类型名称）等字段
     */

    @Operation(summary = "获取全部饰品类型列表")
    @GetMapping("/list")

    public Result<List<ItemType>> list() {

        return Result.success(itemTypeService.list());

    }

    /**
     * 新增一条饰品类型记录。
     * <p>
     * 适用场景：管理员扩展旧版类型字典，如新增特殊活动饰品类别。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验类型名称唯一性等业务规则；</li>
     *   <li>持久化新类型记录。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}，仅管理员可调用。
     * 日志：无 {@code @OperationLog} 注解。
     * </p>
     * @param itemType 类型实体请求体，须包含 {@code typeName}（类型名称，不可为空）
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "新增一条饰品类型记录")
    @PostMapping

    @RequirePermission(PermissionCodes.CATALOG_TYPE)

    public Result<Void> save(@RequestBody ItemType itemType) {

        itemTypeService.save(itemType);

        return Result.success();

    }

    /**
     * 更新已有饰品类型记录。
     * <p>
     * 适用场景：管理员修正类型名称拼写或调整展示顺序等元数据。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>根据 {@code itemType.id} 定位已有记录；</li>
     *   <li>校验并更新可修改字段。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}，仅管理员可调用。
     * 日志：无 {@code @OperationLog} 注解。
     * </p>
     * @param itemType 类型更新请求体，{@code id} 必填且须指向已存在的类型记录；
     *                 可更新 {@code typeName} 等字段
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "更新已有饰品类型记录")
    @PutMapping

    @RequirePermission(PermissionCodes.CATALOG_TYPE)

    public Result<Void> update(@RequestBody ItemType itemType) {

        itemTypeService.update(itemType);

        return Result.success();

    }

    /**
     * 删除指定饰品类型记录。
     * <p>
     * 适用场景：管理员清理废弃的类型条目。
     * 若该类型仍被库存或交易记录引用，服务层将拒绝删除。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>根据 ID 查询类型记录；</li>
     *   <li>校验是否存在关联库存/交易数据；</li>
     *   <li>执行删除。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}，仅管理员可调用。
     * 日志：无 {@code @OperationLog} 注解。
     * </p>
     * @param id 待删除类型的主键 ID，路径变量，不可为空，须为已存在的类型记录
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "删除指定饰品类型记录")
    @DeleteMapping("/{id}")

    @RequirePermission(PermissionCodes.CATALOG_TYPE)

    public Result<Void> delete(@Parameter(description = "待删除类型的主键 ID，路径变量，不可为空，须为已存在的类型记录") @PathVariable Long id) {

        itemTypeService.delete(id);

        return Result.success();

    }

    /**
     * 将旧版饰品类型绑定到新版二级分类。
     * <p>
     * 适用场景：数据迁移或统一分类体系时，建立 {@link ItemType} 与
     * {@link com.csgo.trading.vo.item.ItemCategoryVO} 二级分类的映射关系，
     * 使依赖旧版 {@code itemTypeId} 的历史记录能正确归入新分类统计。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验饰品类型 ID 与二级分类 ID 均存在；</li>
     *   <li>在分类记录的 {@code legacyItemTypeId} 字段写入映射；</li>
     *   <li>刷新分类缓存。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：{@link RequireAdmin}，仅管理员可调用。
     * 日志：无 {@code @OperationLog} 注解。
     * </p>
     * @param id           旧版饰品类型 ID，路径变量，不可为空
     * @param categoryL2Id 目标二级分类 ID，查询参数，不可为空，须为 level=2 的有效分类
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */

    @Operation(summary = "将旧版饰品类型绑定到新版二级分类")
    @PutMapping("/{id}/bind-category")

    @RequirePermission(PermissionCodes.CATALOG_TYPE)

    public Result<Void> bindCategory(@Parameter(description = "旧版饰品类型 ID，路径变量，不可为空") @PathVariable Long id, @Parameter(description = "目标二级分类 ID，查询参数，不可为空，须为 level=2 的有效分类") @RequestParam Long categoryL2Id) {

        itemCategoryService.bindLegacyType(id, categoryL2Id);

        return Result.success();

    }

}

