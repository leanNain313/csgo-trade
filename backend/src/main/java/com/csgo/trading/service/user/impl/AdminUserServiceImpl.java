package com.csgo.trading.service.user.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.constant.UserAdminConstants;
import com.csgo.trading.dto.user.AdminUserCreateDTO;
import com.csgo.trading.dto.user.AdminUserResetPasswordDTO;
import com.csgo.trading.dto.user.AdminUserRoleDTO;
import com.csgo.trading.dto.user.AdminUserStatusDTO;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.enums.UserRole;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.user.AdminUserService;
import com.csgo.trading.service.user.RbacService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.user.AdminUserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 管理员用户管理实现。
 */
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final RbacService rbacService;
    private final MemberPlanService memberPlanService;

    @Override
    public PageResult<AdminUserVO> page(Long current, Long size, String keyword, String role, Integer status) {
        Page<User> page = new Page<>(current == null ? 1 : current, size == null ? 10 : size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword).or().like(User::getEmail, keyword));
        }
        if (StrUtil.isNotBlank(role)) {
            wrapper.eq(User::getRole, role);
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        wrapper.orderByDesc(User::getId);
        Page<User> result = userMapper.selectPage(page, wrapper);
        List<AdminUserVO> records = result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public AdminUserVO create(AdminUserCreateDTO dto) {
        if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.getUsername())) > 0) {
            throw new RuntimeException("用户名已存在");
        }
        if (StrUtil.isNotBlank(dto.getEmail())
                && userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getEmail, dto.getEmail())) > 0) {
            throw new RuntimeException("邮箱已被注册");
        }
        String role = normalizeRole(dto.getRole());
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setRole(role);
        user.setMemberLevel("FREE");
        user.setStatus(1);
        userMapper.insert(user);
        rbacService.assignRolesByCodes(user.getId(), java.util.List.of(role));
        return toVO(user);
    }

    @Override
    public void updateRole(Long id, AdminUserRoleDTO dto) {
        User user = requireUser(id);
        String newRole = normalizeRole(dto.getRole());
        if (UserRole.ADMIN.name().equals(user.getRole()) && UserRole.USER.name().equals(newRole)) {
            long adminCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getRole, UserRole.ADMIN.name()));
            if (adminCount <= 1) {
                throw new RuntimeException("不能取消系统最后一个管理员");
            }
        }
        user.setRole(newRole);
        userMapper.updateById(user);
        rbacService.assignRolesByCodes(id, java.util.List.of(newRole));
    }

    @Override
    public void updateStatus(Long id, AdminUserStatusDTO dto) {
        if (dto.getStatus() == null || (dto.getStatus() != 0 && dto.getStatus() != 1)) {
            throw new RuntimeException("状态只能为 0 或 1");
        }
        Long currentId = UserContext.getUserId();
        if (currentId != null && currentId.equals(id) && dto.getStatus() == 0) {
            throw new RuntimeException("不能禁用当前登录账号");
        }
        User user = requireUser(id);
        if (UserRole.ADMIN.name().equals(user.getRole()) && dto.getStatus() == 0) {
            long enabledAdmins = userMapper.selectCount(new LambdaQueryWrapper<User>()
                    .eq(User::getRole, UserRole.ADMIN.name())
                    .eq(User::getStatus, 1));
            if (enabledAdmins <= 1) {
                throw new RuntimeException("不能禁用系统最后一个启用中的管理员");
            }
        }
        user.setStatus(dto.getStatus());
        userMapper.updateById(user);
    }

    @Override
    public void resetPassword(Long id, AdminUserResetPasswordDTO dto) {
        User user = requireUser(id);
        String raw = dto != null && StrUtil.isNotBlank(dto.getNewPassword())
                ? dto.getNewPassword()
                : UserAdminConstants.DEFAULT_RESET_PASSWORD;
        user.setPassword(passwordEncoder.encode(raw));
        userMapper.updateById(user);
    }

    private User requireUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        return user;
    }

    private String normalizeRole(String role) {
        if (StrUtil.isBlank(role) || UserRole.USER.name().equals(role)) {
            return UserRole.USER.name();
        }
        if (UserRole.ADMIN.name().equals(role)) {
            return UserRole.ADMIN.name();
        }
        throw new RuntimeException("角色只能为 USER 或 ADMIN");
    }

    private AdminUserVO toVO(User user) {
        AdminUserVO vo = BeanUtil.copyProperties(user, AdminUserVO.class);
        if (user.getId() != null) {
            vo.setMemberLevel(memberPlanService.effectiveLevel(user.getId()));
        }
        return vo;
    }
}
