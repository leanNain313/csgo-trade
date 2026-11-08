package com.csgo.trading.service.user.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.dto.user.RbacRolePermissionSaveDTO;
import com.csgo.trading.dto.user.RbacRoleSaveDTO;
import com.csgo.trading.dto.user.RbacUserRoleSaveDTO;
import com.csgo.trading.dto.user.UserAuthCache;
import com.csgo.trading.entity.user.SysPermission;
import com.csgo.trading.entity.user.SysRole;
import com.csgo.trading.entity.user.SysRolePermission;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.entity.user.UserRoleRef;
import com.csgo.trading.mapper.user.SysPermissionMapper;
import com.csgo.trading.mapper.user.SysRoleMapper;
import com.csgo.trading.mapper.user.SysRolePermissionMapper;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.mapper.user.UserRoleRefMapper;
import com.csgo.trading.service.user.RbacService;
import com.csgo.trading.vo.user.RbacPermissionModuleVO;
import com.csgo.trading.vo.user.RbacPermissionVO;
import com.csgo.trading.vo.user.RbacRoleVO;
import com.csgo.trading.vo.user.RbacUserRoleVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * RBAC 服务实现。
 * <p>
 * 用户鉴权快照缓存 10 分钟，角色或权限发生变更时按模式批量失效。
 * 管理员角色在加载时会补齐全部权限，避免误配置导致后台菜单或接口不可见，
 * 与切面里的管理员放行保持一致。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RbacServiceImpl implements RbacService {

    private static final long AUTH_CACHE_MINUTES = 10L;
    private static final Pattern ROLE_CODE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]{1,31}$");

    private final UserMapper userMapper;
    private final UserRoleRefMapper userRoleRefMapper;
    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final SysRolePermissionMapper sysRolePermissionMapper;
    private final RedisCacheService cacheService;

    @Override
    public UserAuthCache auth(Long userId, String legacyRole) {
        String key = CacheKeys.rbacUserAuth(userId);
        Optional<UserAuthCache> cached = cacheService.get(key, UserAuthCache.class);
        if (cached.isPresent()) {
            return cached.get();
        }
        UserAuthCache auth;
        try {
            auth = load(userId, legacyRole);
        } catch (Exception e) {
            // RBAC 表尚未初始化（未执行 member_rbac.sql）时按旧 user.role 兜底，保证登录与基础功能可用
            log.warn("RBAC 鉴权数据加载失败，按旧角色兜底 userId={}: {}", userId, e.getMessage());
            return legacyFallback(legacyRole);
        }
        cacheService.set(key, auth, AUTH_CACHE_MINUTES, TimeUnit.MINUTES);
        return auth;
    }

    /**
     * RBAC 表缺失时的兜底权限：管理员靠切面放行，普通用户给最小可用的自助权限。
     * @param legacyRole 旧 user.role 字段
     * @return 兜底鉴权快照，不写缓存，避免 SQL 初始化后仍读旧数据
     */
    private UserAuthCache legacyFallback(String legacyRole) {
        String role = SysRole.ADMIN.equalsIgnoreCase(legacyRole) ? SysRole.ADMIN : SysRole.USER;
        UserAuthCache auth = new UserAuthCache();
        auth.setRoles(new LinkedHashSet<>(List.of(role)));
        auth.setPrimaryRole(role);
        Set<String> permissions = new LinkedHashSet<>();
        if (SysRole.USER.equals(role)) {
            permissions.add("member:self");
            permissions.add("openapi:self");
            permissions.add("monitor:item:manage");
        }
        auth.setPermissions(permissions);
        return auth;
    }

    @Override
    public void evictUser(Long userId) {
        if (userId != null) {
            cacheService.delete(CacheKeys.rbacUserAuth(userId));
        }
    }

    @Override
    public void assignRolesByCodes(Long userId, java.util.List<String> roleCodes) {
        if (userId == null || CollUtil.isEmpty(roleCodes)) {
            return;
        }
        java.util.List<Long> roleIds = new java.util.ArrayList<>();
        for (String code : roleCodes) {
            SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getRoleCode, code).last("LIMIT 1"));
            if (role != null) {
                roleIds.add(role.getId());
            }
        }
        if (roleIds.isEmpty()) {
            return;
        }
        RbacUserRoleSaveDTO dto = new RbacUserRoleSaveDTO();
        dto.setUserId(userId);
        dto.setRoleIds(roleIds);
        saveUserRoles(dto);
    }

    @Override
    public void assignDefaultRole(Long userId) {
        if (userId == null) {
            return;
        }
        SysRole userRole = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, SysRole.USER).last("LIMIT 1"));
        if (userRole == null) {
            return;
        }
        Long exists = userRoleRefMapper.selectCount(new LambdaQueryWrapper<UserRoleRef>()
                .eq(UserRoleRef::getUserId, userId)
                .eq(UserRoleRef::getRoleId, userRole.getId()));
        if (exists == null || exists == 0) {
            UserRoleRef ref = new UserRoleRef();
            ref.setUserId(userId);
            ref.setRoleId(userRole.getId());
            ref.setCreateTime(LocalDateTime.now());
            try {
                userRoleRefMapper.insert(ref);
            } catch (org.springframework.dao.DuplicateKeyException ignored) {
                // Already bound by a concurrent request.
            }
        }
        evictUser(userId);
    }

    @Override
    public Set<String> permissionCodes(Long userId) {
        User user = userMapper.selectById(userId);
        return auth(userId, user == null ? null : user.getRole()).getPermissions();
    }

    @Override
    public List<RbacRoleVO> listRoles() {
        List<SysRole> roles = sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .orderByAsc(SysRole::getSortOrder)
                .orderByAsc(SysRole::getId));
        List<RbacRoleVO> list = new ArrayList<>();
        for (SysRole role : roles) {
            RbacRoleVO vo = BeanUtil.copyProperties(role, RbacRoleVO.class);
            vo.setPermissionCount(sysRolePermissionMapper.selectCount(new LambdaQueryWrapper<SysRolePermission>()
                    .eq(SysRolePermission::getRoleId, role.getId())));
            vo.setUserCount(userRoleRefMapper.selectCount(new LambdaQueryWrapper<UserRoleRef>()
                    .eq(UserRoleRef::getRoleId, role.getId())));
            list.add(vo);
        }
        return list;
    }

    @Override
    public RbacRoleVO createRole(RbacRoleSaveDTO dto) {
        String code = StrUtil.trimToEmpty(dto.getRoleCode()).toUpperCase();
        if (!ROLE_CODE_PATTERN.matcher(code).matches()) {
            throw new RuntimeException("角色编码只能以大写字母开头，包含大写字母、数字或下划线，长度 2-32");
        }
        Long exists = sysRoleMapper.selectCount(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, code));
        if (exists != null && exists > 0) {
            throw new RuntimeException("角色编码已存在");
        }
        SysRole role = new SysRole();
        role.setRoleCode(code);
        role.setRoleName(StrUtil.trim(dto.getRoleName()));
        role.setDescription(StrUtil.trimToNull(dto.getDescription()));
        role.setBuiltin(0);
        role.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        role.setSortOrder(dto.getSortOrder() == null ? 99 : dto.getSortOrder());
        sysRoleMapper.insert(role);
        return BeanUtil.copyProperties(role, RbacRoleVO.class);
    }

    @Override
    public RbacRoleVO updateRole(Long id, RbacRoleSaveDTO dto) {
        SysRole role = requireRole(id);
        role.setRoleName(StrUtil.trim(dto.getRoleName()));
        role.setDescription(StrUtil.trimToNull(dto.getDescription()));
        if (dto.getStatus() != null) {
            role.setStatus(dto.getStatus());
        }
        if (dto.getSortOrder() != null) {
            role.setSortOrder(dto.getSortOrder());
        }
        sysRoleMapper.updateById(role);
        evictAllUsers();
        return BeanUtil.copyProperties(role, RbacRoleVO.class);
    }

    @Override
    public List<RbacPermissionModuleVO> listPermissionModules() {
        List<SysPermission> permissions = sysPermissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getModule)
                .orderByAsc(SysPermission::getSortOrder)
                .orderByAsc(SysPermission::getId));
        Map<String, List<RbacPermissionVO>> grouped = new LinkedHashMap<>();
        for (SysPermission permission : permissions) {
            RbacPermissionVO vo = BeanUtil.copyProperties(permission, RbacPermissionVO.class);
            grouped.computeIfAbsent(permission.getModule(), ignored -> new ArrayList<>()).add(vo);
        }
        List<RbacPermissionModuleVO> modules = new ArrayList<>();
        grouped.forEach((module, perms) -> {
            RbacPermissionModuleVO moduleVO = new RbacPermissionModuleVO();
            moduleVO.setModule(module);
            moduleVO.setPermissions(perms);
            modules.add(moduleVO);
        });
        return modules;
    }

    @Override
    public Set<Long> rolePermissionIds(Long roleId) {
        List<SysRolePermission> rows = sysRolePermissionMapper.selectList(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        Set<Long> ids = new LinkedHashSet<>();
        for (SysRolePermission row : rows) {
            ids.add(row.getPermId());
        }
        return ids;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRolePermissions(RbacRolePermissionSaveDTO dto) {
        requireRole(dto.getRoleId());
        sysRolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, dto.getRoleId()));
        Set<Long> distinct = new LinkedHashSet<>();
        if (CollUtil.isNotEmpty(dto.getPermIds())) {
            distinct.addAll(dto.getPermIds());
        }
        LocalDateTime now = LocalDateTime.now();
        for (Long permId : distinct) {
            if (permId == null) {
                continue;
            }
            SysRolePermission row = new SysRolePermission();
            row.setRoleId(dto.getRoleId());
            row.setPermId(permId);
            row.setCreateTime(now);
            sysRolePermissionMapper.insert(row);
        }
        evictAllUsers();
    }

    @Override
    public RbacUserRoleVO userRoles(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        RbacUserRoleVO vo = new RbacUserRoleVO();
        vo.setUserId(userId);
        vo.setUsername(user.getUsername());
        vo.setRoles(listRoles());
        List<UserRoleRef> refs = userRoleRefMapper.selectList(new LambdaQueryWrapper<UserRoleRef>()
                .eq(UserRoleRef::getUserId, userId));
        List<Long> roleIds = new ArrayList<>();
        for (UserRoleRef ref : refs) {
            roleIds.add(ref.getRoleId());
        }
        vo.setRoleIds(roleIds);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveUserRoles(RbacUserRoleSaveDTO dto) {
        User user = userMapper.selectById(dto.getUserId());
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        List<Long> roleIds = dto.getRoleIds() == null ? List.of() : dto.getRoleIds();
        Set<Long> distinct = new LinkedHashSet<>();
        for (Long roleId : roleIds) {
            if (roleId != null) {
                distinct.add(roleId);
            }
        }
        if (distinct.isEmpty()) {
            throw new RuntimeException("请至少为用户分配一个角色");
        }
        List<SysRole> roles = sysRoleMapper.selectBatchIds(distinct);
        if (roles.size() != distinct.size()) {
            throw new RuntimeException("包含不存在的角色");
        }
        userRoleRefMapper.delete(new LambdaQueryWrapper<UserRoleRef>()
                .eq(UserRoleRef::getUserId, dto.getUserId()));
        LocalDateTime now = LocalDateTime.now();
        boolean admin = false;
        for (Long roleId : distinct) {
            UserRoleRef ref = new UserRoleRef();
            ref.setUserId(dto.getUserId());
            ref.setRoleId(roleId);
            ref.setCreateTime(now);
            userRoleRefMapper.insert(ref);
        }
        for (SysRole role : roles) {
            if (SysRole.ADMIN.equals(role.getRoleCode())) {
                admin = true;
            }
        }
        user.setRole(admin ? SysRole.ADMIN : SysRole.USER);
        userMapper.updateById(user);
        evictUser(dto.getUserId());
    }

    // ------------------------------------------------------------------
    // 内部加载与工具方法
    // ------------------------------------------------------------------

    /**
     * 从关联表加载用户鉴权快照；无角色时回落到旧 role 字段与默认 USER 角色。
     * @param userId 用户 ID
     * @param legacyRole 旧 user.role 值
     * @return 鉴权快照
     */
    private UserAuthCache load(Long userId, String legacyRole) {
        UserAuthCache cache = new UserAuthCache();
        Set<String> roleCodes = new LinkedHashSet<>();
        List<SysRole> roles = resolveRoles(userId, legacyRole);
        for (SysRole role : roles) {
            roleCodes.add(role.getRoleCode());
        }
        cache.setRoles(roleCodes);
        cache.setPrimaryRole(roleCodes.contains(SysRole.ADMIN) ? SysRole.ADMIN : (roleCodes.isEmpty() ? SysRole.USER : roleCodes.iterator().next()));
        cache.setPermissions(resolvePermissions(roles));
        return cache;
    }

    private List<SysRole> resolveRoles(Long userId, String legacyRole) {
        List<UserRoleRef> refs = userRoleRefMapper.selectList(new LambdaQueryWrapper<UserRoleRef>()
                .eq(UserRoleRef::getUserId, userId));
        if (CollUtil.isNotEmpty(refs)) {
            Set<Long> roleIds = new LinkedHashSet<>();
            for (UserRoleRef ref : refs) {
                roleIds.add(ref.getRoleId());
            }
            List<SysRole> roles = sysRoleMapper.selectBatchIds(roleIds);
            List<SysRole> enabled = roles.stream()
                    .filter(role -> role.getStatus() == null || role.getStatus() == 1)
                    .sorted(Comparator.comparing(SysRole::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder())))
                    .toList();
            if (CollUtil.isNotEmpty(enabled)) {
                return enabled;
            }
        }
        SysRole fallback = StrUtil.isBlank(legacyRole) ? null
                : sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, legacyRole).last("LIMIT 1"));
        if (fallback == null) {
            fallback = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, SysRole.USER).last("LIMIT 1"));
        }
        return fallback == null ? List.of() : List.of(fallback);
    }

    /**
     * 计算权限码。管理员拥有全部权限；其他角色取角色权限关联。
     * @param roles 用户角色
     * @return 权限码集合
     */
    private Set<String> resolvePermissions(List<SysRole> roles) {
        Set<String> permissions = new LinkedHashSet<>();
        if (roles.isEmpty()) {
            return permissions;
        }
        boolean admin = roles.stream().anyMatch(role -> SysRole.ADMIN.equals(role.getRoleCode()));
        if (admin) {
            List<SysPermission> all = sysPermissionMapper.selectList(null);
            for (SysPermission permission : all) {
                permissions.add(permission.getPermCode());
            }
            return permissions;
        }
        Set<Long> roleIds = new LinkedHashSet<>();
        for (SysRole role : roles) {
            roleIds.add(role.getId());
        }
        List<SysRolePermission> links = sysRolePermissionMapper.selectList(new LambdaQueryWrapper<SysRolePermission>()
                .in(SysRolePermission::getRoleId, roleIds));
        if (links.isEmpty()) {
            return permissions;
        }
        Set<Long> permIds = new LinkedHashSet<>();
        for (SysRolePermission link : links) {
            permIds.add(link.getPermId());
        }
        List<SysPermission> perms = sysPermissionMapper.selectBatchIds(permIds);
        for (SysPermission permission : perms) {
            permissions.add(permission.getPermCode());
        }
        return permissions;
    }

    private SysRole requireRole(Long id) {
        SysRole role = id == null ? null : sysRoleMapper.selectById(id);
        if (role == null) {
            throw new RuntimeException("角色不存在");
        }
        return role;
    }

    private void evictAllUsers() {
        cacheService.deleteByPattern(CacheKeys.RBAC_USER_AUTH_PATTERN);
    }
}
