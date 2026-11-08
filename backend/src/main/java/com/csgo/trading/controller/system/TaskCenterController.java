package com.csgo.trading.controller.system;

import com.csgo.trading.common.Result;
import com.csgo.trading.service.system.SysJobTaskService;
import com.csgo.trading.vo.system.SysJobTaskVO;
import com.csgo.trading.vo.system.TaskCenterPageVO;
import com.csgo.trading.vo.system.TaskRecentVO;
import lombok.RequiredArgsConstructor;
import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.constant.PermissionCodes;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 任务中心接口控制器。
 * <p>
 * 为管理员提供手动、定时、队列任务的分页查询、详情、失败重试与删除。
 * 所有接口挂载在 {@code /api/admin/tasks}。
 * </p>
 * <p>
 * 权限要求：类级别 {@code hasRole('ADMIN')}。本控制器只读与运维操作均不记操作日志，避免与任务记录互相嵌套。
 * </p>
 */
@Tag(name = "任务中心", description = "后台任务分页、详情、重试与删除")
@RestController
@RequestMapping("/api/admin/tasks")
@RequiredArgsConstructor
@CrossOrigin
@RequirePermission(PermissionCodes.SYSTEM_TASK)
public class TaskCenterController {

    private final SysJobTaskService taskService;

    /**
     * 分页查询任务中心记录。
     * <p>
     * 适用场景：任务中心表格。支持按状态、类型和关键字筛选，并返回进行中数量。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>接收筛选与分页参数；</li>
     *   <li>按条件查询 {@code sys_job_task}；</li>
     *   <li>返回当前页与待执行、执行中合计。</li>
     * </ol>
     * </p>
     * @param status 状态，可选，PENDING / RUNNING / SUCCESS / FAIL
     * @param taskType 类型，可选，MANUAL / SCHEDULED / QUEUE
     * @param keyword 关键字，可选，匹配名称、描述与任务标识
     * @param current 页码，默认 1
     * @param size 每页条数，默认 20，最大 100
     * @return 分页任务与 runningCount
     */
    @Operation(summary = "分页查询任务中心记录")
    @GetMapping
    public Result<TaskCenterPageVO> page(
            @Parameter(description = "状态，可选，PENDING / RUNNING / SUCCESS / FAIL") @RequestParam(required = false) String status,
            @Parameter(description = "类型，可选，MANUAL / SCHEDULED / QUEUE") @RequestParam(required = false) String taskType,
            @Parameter(description = "关键字，可选，匹配名称、描述与任务标识") @RequestParam(required = false) String keyword,
            @Parameter(description = "页码，默认 1") @RequestParam(defaultValue = "1") long current,
            @Parameter(description = "每页条数，默认 20，最大 100") @RequestParam(defaultValue = "20") long size) {
        return Result.success(taskService.page(status, taskType, keyword, current, size));
    }

    /**
     * 查询最近任务，供右上角抽屉每 5 秒轮询。
     * @param limit 条数，默认 20，最大 50
     * @return 最近任务与进行中数量
     */
    @Operation(summary = "查询最近任务，供右上角抽屉每 5 秒轮询")
    @GetMapping("/recent")
    public Result<TaskRecentVO> recent(@Parameter(description = "条数，默认 20，最大 50") @RequestParam(defaultValue = "20") int limit) {
        return Result.success(taskService.recent(limit));
    }

    /**
     * 查询单条任务详情。
     * @param id 任务主键
     * @return 任务视图
     * @throws RuntimeException 任务不存在时由全局异常处理返回失败提示
     */
    @Operation(summary = "查询单条任务详情")
    @GetMapping("/{id}")
    public Result<SysJobTaskVO> detail(@Parameter(description = "任务主键") @PathVariable Long id) {
        return Result.success(taskService.get(id));
    }

    /**
     * 重试失败任务。队列任务重新入队，手动与定时任务立即再执行一次。
     * @param id 失败任务主键
     * @return 成功无数据
     * @throws RuntimeException 非失败任务或无法再次提交
     */
    @Operation(summary = "重试失败任务")
    @PostMapping("/{id}/retry")
    public Result<Void> retry(@Parameter(description = "失败任务主键") @PathVariable Long id) {
        taskService.retry(id);
        return Result.success();
    }

    /**
     * 删除任务。执行中的任务会被拒绝。
     * @param id 任务主键
     * @return 成功无数据
     * @throws RuntimeException 任务不存在或仍在执行
     */
    @Operation(summary = "删除任务")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@Parameter(description = "任务主键") @PathVariable Long id) {
        taskService.delete(id);
        return Result.success();
    }
}
