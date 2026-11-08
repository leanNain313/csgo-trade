package com.csgo.trading.controller.user;

import com.csgo.trading.annotation.OperationLog;
import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.common.Result;
import com.csgo.trading.constant.PermissionCodes;
import com.csgo.trading.dto.user.RbacRolePermissionSaveDTO;
import com.csgo.trading.dto.user.RbacRoleSaveDTO;
import com.csgo.trading.dto.user.RbacUserRoleSaveDTO;
import com.csgo.trading.service.user.RbacService;
import com.csgo.trading.vo.user.RbacPermissionModuleVO;
import com.csgo.trading.vo.user.RbacRoleVO;
import com.csgo.trading.vo.user.RbacUserRoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * RBAC 角色与权限管理接口。
 * <p>
 * 路径 {@code /api/admin/rbac}，仅拥有 {@code system:role:manage} 权限的管理员可用。
 * 负责角色增改、角色权限分配、用户角色分配。权限点本身在数据库初始化时登记。
 * </p>
 */
@Tag(name = "角色权限管理", description = "RBAC 角色、权限分配与用户角色")
@RestController
@RequestMapping("/api/admin/rbac")
@RequiredArgsConstructor
@CrossOrigin
@RequirePermission(PermissionCodes.SYSTEM_ROLE)
public class RbacController {

    private final RbacService rbacService;

    @Operation(summary = "角色列表")
    @GetMapping("/roles")
    public Result<List<RbacRoleVO>> roles() {
        return Result.success(rbacService.listRoles());
    }

    @Operation(summary = "新建角色")
    @PostMapping("/roles")
    @OperationLog(value = "新建角色", description = "管理员新建 RBAC 角色")
    public Result<RbacRoleVO> createRole(@Valid @RequestBody RbacRoleSaveDTO dto) {
        return Result.success(rbacService.createRole(dto));
    }

    @Operation(summary = "修改角色")
    @PutMapping("/roles/{id}")
    @OperationLog(value = "修改角色", description = "管理员修改 RBAC 角色")
    public Result<RbacRoleVO> updateRole(@Parameter(description = "角色 ID") @PathVariable Long id,
                                         @Valid @RequestBody RbacRoleSaveDTO dto) {
        return Result.success(rbacService.updateRole(id, dto));
    }

    @Operation(summary = "权限点（按模块分组）")
    @GetMapping("/permissions")
    public Result<List<RbacPermissionModuleVO>> permissionModules() {
        return Result.success(rbacService.listPermissionModules());
    }

    @Operation(summary = "角色已分配权限 ID")
    @GetMapping("/roles/{id}/permissions")
    public Result<Set<Long>> rolePermissions(@Parameter(description = "角色 ID") @PathVariable Long id) {
        return Result.success(rbacService.rolePermissionIds(id));
    }

    @Operation(summary = "保存角色权限")
    @PutMapping("/roles/{id}/permissions")
    @OperationLog(value = "保存角色权限", description = "管理员调整角色权限")
    public Result<Void> saveRolePermissions(@Parameter(description = "角色 ID") @PathVariable Long id,
                                            @RequestBody RbacRolePermissionSaveDTO dto) {
        dto.setRoleId(id);
        rbacService.saveRolePermissions(dto);
        return Result.success();
    }

    @Operation(summary = "查询用户角色绑定")
    @GetMapping("/users/{userId}/roles")
    public Result<RbacUserRoleVO> userRoles(@Parameter(description = "用户 ID") @PathVariable Long userId) {
        return Result.success(rbacService.userRoles(userId));
    }

    @Operation(summary = "保存用户角色")
    @PutMapping("/users/{userId}/roles")
    @OperationLog(value = "保存用户角色", description = "管理员调整用户角色")
    public Result<Void> saveUserRoles(@Parameter(description = "用户 ID") @PathVariable Long userId,
                                      @RequestBody RbacUserRoleSaveDTO dto) {
        dto.setUserId(userId);
        rbacService.saveUserRoles(dto);
        return Result.success();
    }
}
