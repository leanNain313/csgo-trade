package com.csgo.trading.controller.user;

import com.csgo.trading.annotation.OperationLog;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.dto.user.AdminUserCreateDTO;
import com.csgo.trading.dto.user.AdminUserResetPasswordDTO;
import com.csgo.trading.dto.user.AdminUserRoleDTO;
import com.csgo.trading.dto.user.AdminUserStatusDTO;
import com.csgo.trading.service.user.AdminUserService;
import com.csgo.trading.vo.user.AdminUserVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.constant.PermissionCodes;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 管理员用户管理接口。
 */
@Tag(name = "用户管理", description = "管理员维护用户、角色、状态与密码")
@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@CrossOrigin
@RequirePermission(PermissionCodes.SYSTEM_USER)
public class AdminUserController {

    private final AdminUserService adminUserService;

    @Operation(summary = "分页查询用户")
    @GetMapping("/page")
    public Result<PageResult<AdminUserVO>> page(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "关键字") @RequestParam(required = false) String keyword,
            @Parameter(description = "角色，USER 或 ADMIN") @RequestParam(required = false) String role,
            @Parameter(description = "状态") @RequestParam(required = false) Integer status) {
        return Result.success(adminUserService.page(current, size, keyword, role, status));
    }

    @Operation(summary = "创建用户")
    @PostMapping
    @OperationLog(value = "创建用户", description = "管理员创建用户")
    public Result<AdminUserVO> create(@Valid @RequestBody AdminUserCreateDTO dto) {
        return Result.success(adminUserService.create(dto));
    }

    @Operation(summary = "修改用户角色")
    @PutMapping("/{id}/role")
    @OperationLog(value = "修改用户角色", description = "管理员修改用户角色")
    public Result<Void> updateRole(@Parameter(description = "主键 ID") @PathVariable Long id, @Valid @RequestBody AdminUserRoleDTO dto) {
        adminUserService.updateRole(id, dto);
        return Result.success();
    }

    @Operation(summary = "修改用户启停状态")
    @PutMapping("/{id}/status")
    @OperationLog(value = "修改用户状态", description = "管理员启用或禁用用户")
    public Result<Void> updateStatus(@Parameter(description = "主键 ID") @PathVariable Long id, @Valid @RequestBody AdminUserStatusDTO dto) {
        adminUserService.updateStatus(id, dto);
        return Result.success();
    }

    @Operation(summary = "重置用户密码")
    @PutMapping("/{id}/reset-password")
    @OperationLog(value = "重置用户密码", description = "管理员重置用户密码")
    public Result<Void> resetPassword(@Parameter(description = "主键 ID") @PathVariable Long id,
                                      @RequestBody(required = false) AdminUserResetPasswordDTO dto) {
        adminUserService.resetPassword(id, dto != null ? dto : new AdminUserResetPasswordDTO());
        return Result.success();
    }
}
