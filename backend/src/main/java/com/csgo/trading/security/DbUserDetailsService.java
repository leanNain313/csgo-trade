package com.csgo.trading.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.enums.UserRole;
import com.csgo.trading.mapper.user.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 按用户名加载账号，供 Spring Security 使用。
 */
@Service
@RequiredArgsConstructor
public class DbUserDetailsService implements UserDetailsService {

    private final UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        boolean enabled = user.getStatus() == null || user.getStatus() == 1;
        String role = user.getRole() != null ? user.getRole() : UserRole.USER.name();
        return new LoginUserDetails(user.getId(), user.getUsername(), user.getPassword(), role, enabled);
    }
}
