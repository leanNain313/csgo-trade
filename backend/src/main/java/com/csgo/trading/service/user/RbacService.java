package com.csgo.trading.service.user;

import com.csgo.trading.dto.user.RbacRolePermissionSaveDTO;
import com.csgo.trading.dto.user.RbacRoleSaveDTO;
import com.csgo.trading.dto.user.RbacUserRoleSaveDTO;
import com.csgo.trading.dto.user.UserAuthCache;
import com.csgo.trading.vo.user.RbacPermissionModuleVO;
import com.csgo.trading.vo.user.RbacPermissionVO;
import com.csgo.trading.vo.user.RbacRoleVO;
import com.csgo.trading.vo.user.RbacUserRoleVO;

import java.util.List;
import java.util.Set;

/**
 * RBAC 服务：加载用户权限快照，并提供管理端角色、权限分配能力。
 */
public interface RbacService {
    /**
     * 获取用户鉴权快照，优先读取 Redis，未命中时从关联表加载。
     * @param userId 用户 ID
     * @param legacyRole 旧 user.role 字段，用于迁移期兜底
     * @return 角色、权限与主角色
     */
    UserAuthCache auth(Long userId, String legacyRole);

    /**
     * 为新注册用户绑定默认 USER 角色。
     * @param userId 新用户 ID
     */
    void assignDefaultRole(Long userId);

    /**
     * 按角色编码全量替换用户角色，供旧「设为管理员」入口保持与 user_role 一致。
     * @param userId 用户 ID
     * @param roleCodes 角色编码
     */
    void assignRolesByCodes(Long userId, java.util.List<String> roleCodes);

    /**
     * 使一个用户的鉴权缓存立即失效。
     * @param userId 用户 ID
     */
    void evictUser(Long userId);

    /**
     * 读取角色列表。
     * @return 启用角色列表
     */
    List<RbacRoleVO> listRoles();

    /**
     * 新建角色。
     * @param dto 角色信息
     * @return 新角色
     */
    RbacRoleVO createRole(RbacRoleSaveDTO dto);

    /**
     * 修改角色名称、说明、状态与排序。
     * @param id 角色 ID
     * @param dto 角色信息
     * @return 修改后的角色
     */
    RbacRoleVO updateRole(Long id, RbacRoleSaveDTO dto);

    /**
     * 查询按模块分组的全部权限。
     * @return 权限模块列表
     */
    List<RbacPermissionModuleVO> listPermissionModules();

    /**
     * 查询角色已分配的权限 ID。
     * @param roleId 角色 ID
     * @return 权限 ID 集合
     */
    Set<Long> rolePermissionIds(Long roleId);

    /**
     * 全量保存角色权限。
     * @param dto 角色与权限 ID
     */
    void saveRolePermissions(RbacRolePermissionSaveDTO dto);

    /**
     * 查询用户角色绑定。
     * @param userId 用户 ID
     * @return 用户角色视图
     */
    RbacUserRoleVO userRoles(Long userId);

    /**
     * 全量保存用户角色绑定。
     * @param dto 用户与角色 ID
     */
    void saveUserRoles(RbacUserRoleSaveDTO dto);

    /**
     * 读取用户当前权限码集合，供会员接口返回。
     * @param userId 用户 ID
     * @return 权限码集合
     */
    Set<String> permissionCodes(Long userId);
}
