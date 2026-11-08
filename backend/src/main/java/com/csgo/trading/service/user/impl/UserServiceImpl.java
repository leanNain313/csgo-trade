package com.csgo.trading.service.user.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.dto.user.UserAuthCache;
import com.csgo.trading.dto.user.UserLoginDTO;
import com.csgo.trading.dto.user.UserRegisterDTO;
import com.csgo.trading.dto.user.UserResetPasswordDTO;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.enums.UserRole;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.user.RbacService;
import com.csgo.trading.service.user.UserService;
import com.csgo.trading.service.user.VerificationCodeService;
import com.csgo.trading.util.JwtUtil;
import com.csgo.trading.vo.user.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;

/**
 * 用户账户服务：注册、登录、资料、重置密码；密码使用 BCrypt。
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final JwtUtil jwtUtil;
    private final VerificationCodeService verificationCodeService;
    private final PasswordEncoder passwordEncoder;
    private final RbacService rbacService;
    private final MemberPlanService memberPlanService;

    @Override
    public UserVO register(UserRegisterDTO dto) {
        if (!verificationCodeService.verify(dto.getEmail(), "REGISTER", dto.getVerificationCode())) {
            throw new RuntimeException("验证码错误或已过期");
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, dto.getUsername());
        if (userMapper.selectCount(wrapper) > 0) {
            throw new RuntimeException("用户名已存在");
        }
        LambdaQueryWrapper<User> emailWrapper = new LambdaQueryWrapper<>();
        emailWrapper.eq(User::getEmail, dto.getEmail());
        if (userMapper.selectCount(emailWrapper) > 0) {
            throw new RuntimeException("邮箱已被注册");
        }
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setRole(UserRole.USER.name());
        user.setMemberLevel("FREE");
        user.setStatus(1);
        userMapper.insert(user);
        rbacService.assignDefaultRole(user.getId());
        return toUserVO(user);
    }

    @Override
    public UserVO login(UserLoginDTO dto) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, dto.getUsername());
        User user = userMapper.selectOne(wrapper);
        if (user == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new RuntimeException("账号已禁用，请联系管理员");
        }
        return toUserVO(user);
    }

    @Override
    public UserVO getProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        return toProfileVO(user);
    }

    /**
     * 将当前用户信息转换为视图并签发 JWT。
     * @param user 用户实体
     * @return 登录信息
     */
    private UserVO toUserVO(User user) {
        String role = user.getRole() != null ? user.getRole() : UserRole.USER.name();
        UserVO vo = buildProfile(user, role);
        vo.setToken(jwtUtil.generateToken(user.getId(), user.getUsername(), role));
        return vo;
    }

    private UserVO toProfileVO(User user) {
        String role = user.getRole() != null ? user.getRole() : UserRole.USER.name();
        return buildProfile(user, role);
    }

    private UserVO buildProfile(User user, String role) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setEmail(user.getEmail());
        UserAuthCache auth = rbacService.auth(user.getId(), role);
        // 以 RBAC 主角色为准：通过「角色分配」授予 ADMIN 的用户，前端菜单应当同步放开
        vo.setRole(auth.getPrimaryRole() != null ? auth.getPrimaryRole() : role);
        vo.setMemberLevel(memberPlanService.effectiveLevel(user.getId()));
        vo.setMemberExpireTime(user.getMemberExpireTime());
        vo.setRoles(new ArrayList<>(auth.getRoles()));
        vo.setPermissions(new ArrayList<>(auth.getPermissions()));
        return vo;
    }

    @Override
    public void resetPassword(UserResetPasswordDTO dto) {
        if (!verificationCodeService.verify(dto.getEmail(), "RESET_PASSWORD", dto.getVerificationCode())) {
            throw new RuntimeException("验证码错误或已过期");
        }
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getEmail, dto.getEmail());
        User user = userMapper.selectOne(wrapper);
        if (user == null) {
            throw new RuntimeException("该邮箱未注册");
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword()));
        userMapper.updateById(user);
    }
}
