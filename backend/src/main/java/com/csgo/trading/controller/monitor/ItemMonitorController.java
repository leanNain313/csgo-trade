package com.csgo.trading.controller.monitor;

import com.csgo.trading.annotation.OperationLog;
import com.csgo.trading.common.Result;
import com.csgo.trading.dto.monitor.ItemMonitorGroupSaveDTO;
import com.csgo.trading.dto.monitor.ItemMonitorGroupUpdateDTO;
import com.csgo.trading.dto.monitor.ItemMonitorImportDTO;
import com.csgo.trading.dto.monitor.ItemMonitorSaveDTO;
import com.csgo.trading.dto.monitor.ItemMonitorSortDTO;
import com.csgo.trading.dto.monitor.ItemMonitorUpdateDTO;
import com.csgo.trading.service.monitor.ItemMonitorGroupService;
import com.csgo.trading.service.monitor.ItemMonitorService;
import com.csgo.trading.vo.monitor.ItemMonitorGroupVO;
import com.csgo.trading.vo.monitor.ItemMonitorImportVO;
import com.csgo.trading.vo.monitor.ItemMonitorVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 饰品监控列表接口。
 * <p>
 * 提供监控分组和分组内饰品的查询、新增、修改、删除。路径前缀 {@code /api/item-monitor}。
 * 服务层一律按当前登录用户过滤，用户只能看到并操作自己的关注列表。
 * </p>
 * <p>
 * 权限说明：全部接口要求已登录，无管理员限制。写操作记录 {@link OperationLog}。
 * </p>
 */
@Tag(name = "饰品监控", description = "监控分组与监控饰品维护")
@RestController
@RequestMapping("/api/item-monitor")
@RequiredArgsConstructor
@CrossOrigin
public class ItemMonitorController {

    private final ItemMonitorGroupService itemMonitorGroupService;
    private final ItemMonitorService itemMonitorService;

    /**
     * 查询当前用户的监控分组，用于前端标签页。
     * <p>
     * 处理流程：读取登录用户 ID，返回该用户的分组及每个分组的饰品数量。
     * 权限：已登录用户。日志：只读，不记操作日志。
     * </p>
     * @return {@code data} 为 {@link ItemMonitorGroupVO} 列表
     */
    @Operation(summary = "查询当前用户的监控分组，用于前端标签页")
    @GetMapping("/groups")
    public Result<List<ItemMonitorGroupVO>> listGroups() {
        return Result.success(itemMonitorGroupService.listMine());
    }

    /**
     * 新建一个监控分组。
     * <p>
     * 处理流程：校验名称与备注长度，以当前用户为创建人写入分组。
     * 权限：已登录用户。日志：操作类型「饰品监控」，描述「新建监控分组」。
     * </p>
     * @param dto 分组名称（必填）和备注（可选）
     * @return 新建后的分组，含主键，便于前端切到新标签
     */
    @Operation(summary = "新建一个监控分组")
    @PostMapping("/groups")
    @OperationLog(value = "饰品监控", description = "新建监控分组")
    public Result<ItemMonitorGroupVO> createGroup(@Valid @RequestBody ItemMonitorGroupSaveDTO dto) {
        return Result.success(itemMonitorGroupService.create(dto));
    }

    /**
     * 修改当前用户的分组名称或备注。
     * <p>
     * 处理流程：校验归属后只更新分组名称和备注。
     * 权限：已登录用户，且只能改自己的分组。日志：操作类型「饰品监控」，描述「修改监控分组」。
     * </p>
     * @param dto 分组 ID、新名称、新备注
     * @return 空成功响应
     */
    @Operation(summary = "修改当前用户的分组名称或备注")
    @PutMapping("/groups")
    @OperationLog(value = "饰品监控", description = "修改监控分组")
    public Result<Void> updateGroup(@Valid @RequestBody ItemMonitorGroupUpdateDTO dto) {
        itemMonitorGroupService.update(dto);
        return Result.success();
    }

    /**
     * 删除当前用户的一个分组，以及分组里的监控饰品。
     * <p>
     * 权限：已登录用户，且只能删自己的分组。日志：操作类型「饰品监控」，描述「删除监控分组」。
     * </p>
     * @param id 分组主键
     * @return 空成功响应
     */
    @Operation(summary = "删除当前用户的一个分组，以及分组里的监控饰品")
    @DeleteMapping("/groups/{id}")
    @OperationLog(value = "饰品监控", description = "删除监控分组")
    public Result<Void> deleteGroup(@Parameter(description = "分组主键") @PathVariable Long id) {
        itemMonitorGroupService.delete(id);
        return Result.success();
    }

    /**
     * 查询当前用户某个分组下的监控饰品列表。
     * <p>
     * 权限：已登录用户；分组不属于自己时服务层拒绝。日志：只读，不记操作日志。
     * </p>
     * @param groupId 分组主键，必填
     * @return {@code data} 为 {@link ItemMonitorVO} 列表
     */
    @Operation(summary = "查询当前用户某个分组下的监控饰品列表")
    @GetMapping("/items")
    public Result<List<ItemMonitorVO>> listItems(@Parameter(description = "分组主键，必填") @RequestParam Long groupId) {
        return Result.success(itemMonitorService.listByGroup(groupId));
    }

    /**
     * 把一件目录饰品加入当前用户的分组。
     * <p>
     * 处理流程：确认分组归属后，按 goodId 从市场目录拷贝中文名、英文名、图片和磨损再入库。
     * 权限：已登录用户。日志：操作类型「饰品监控」，描述「加入监控饰品」。
     * </p>
     * @param dto 分组 ID、饰品 goodId、可选备注
     * @return 新建后的监控记录
     */
    @Operation(summary = "把一件目录饰品加入当前用户的分组")
    @PostMapping("/items")
    @OperationLog(value = "饰品监控", description = "加入监控饰品")
    public Result<ItemMonitorVO> createItem(@Valid @RequestBody ItemMonitorSaveDTO dto) {
        return Result.success(itemMonitorService.create(dto));
    }

    /**
     * 从当前用户的持有库存中选择饰品，导入到指定分组。
     * <p>
     * 处理流程：确认分组归属后，只接受本人未售出库存中的 goodId，再从市场目录拷贝快照。
     * 分组里已有的饰品记入跳过数量。
     * 权限：已登录用户。日志：操作类型「饰品监控」，描述「从库存导入监控饰品」。
     * </p>
     * @param dto 分组 ID 和待导入的 goodId 列表
     * @return 新加入数量与跳过数量
     */
    @Operation(summary = "从当前用户的持有库存中选择饰品，导入到指定分组")
    @PostMapping("/items/import")
    @OperationLog(value = "饰品监控", description = "从库存导入监控饰品")
    public Result<ItemMonitorImportVO> importItems(@Valid @RequestBody ItemMonitorImportDTO dto) {
        return Result.success(itemMonitorService.importFromInventory(dto));
    }

    /**
     * 保存当前分组拖动后的展示顺序。
     * <p>
     * 权限：已登录用户，且只能排自己的分组。日志：操作类型「饰品监控」，描述「调整监控饰品顺序」。
     * </p>
     * @param dto 分组 ID 和拖动后的记录 ID
     * @return 空成功响应
     */
    @Operation(summary = "保存当前分组拖动后的展示顺序")
    @PutMapping("/items/sort")
    @OperationLog(value = "饰品监控", description = "调整监控饰品顺序")
    public Result<Void> sortItems(@Valid @RequestBody ItemMonitorSortDTO dto) {
        itemMonitorService.sort(dto);
        return Result.success();
    }

    /**
     * 修改当前用户某条监控记录的备注。
     * <p>
     * 权限：已登录用户，且只能改自己的记录。日志：操作类型「饰品监控」，描述「修改监控饰品」。
     * </p>
     * @param dto 监控记录 ID 与新备注
     * @return 空成功响应
     */
    @Operation(summary = "修改当前用户某条监控记录的备注")
    @PutMapping("/items")
    @OperationLog(value = "饰品监控", description = "修改监控饰品")
    public Result<Void> updateItem(@Valid @RequestBody ItemMonitorUpdateDTO dto) {
        itemMonitorService.update(dto);
        return Result.success();
    }

    /**
     * 从当前用户的关注列表移除一件饰品。已入库的 K 线保留。
     * <p>
     * 权限：已登录用户，且只能删自己的记录。日志：操作类型「饰品监控」，描述「移除监控饰品」。
     * </p>
     * @param id 监控记录主键
     * @return 空成功响应
     */
    @Operation(summary = "从当前用户的关注列表移除一件饰品")
    @DeleteMapping("/items/{id}")
    @OperationLog(value = "饰品监控", description = "移除监控饰品")
    public Result<Void> deleteItem(@Parameter(description = "监控记录主键") @PathVariable Long id) {
        itemMonitorService.delete(id);
        return Result.success();
    }
}
