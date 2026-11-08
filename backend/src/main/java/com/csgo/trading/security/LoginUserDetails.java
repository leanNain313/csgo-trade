package com.csgo.trading.security;

import com.csgo.trading.enums.UserRole;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Spring Security 用户主体，承载 JWT/数据库中的身份与启用状态。
 * <p>
 * authorities 由「ROLE_主角色 + ROLE_各角色 + 权限码」组成，既兼容既有 {@code hasRole}
 * 判断，也支持基于权限码的方法级校验。
 * </p>
 */
@Getter
public class LoginUserDetails implements UserDetails {

    private final Long userId;
    private final String username;
    private final String password;
    private final String role;
    private final boolean enabled;
    private final Set<String> roles;
    private final Set<String> permissions;

    public LoginUserDetails(Long userId, String username, String password, String role, boolean enabled) {
        this(userId, username, password, role, enabled, List.of(role == null ? UserRole.USER.name() : role), List.of());
    }

    public LoginUserDetails(Long userId, String username, String password, String role, boolean enabled,
                            Collection<String> roles, Collection<String> permissions) {
        this.userId = userId;
        this.username = username;
        this.password = password;
        this.role = role != null ? role : UserRole.USER.name();
        this.enabled = enabled;
        this.roles = roles == null ? new LinkedHashSet<>() : new LinkedHashSet<>(roles);
        this.roles.add(this.role);
        this.permissions = permissions == null ? new LinkedHashSet<>() : new LinkedHashSet<>(permissions);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<String> authorities = new LinkedHashSet<>();
        for (String each : roles) {
            authorities.add("ROLE_" + each);
        }
        authorities.addAll(permissions);
        List<GrantedAuthority> result = new ArrayList<>(authorities.size());
        for (String authority : authorities) {
            result.add(new SimpleGrantedAuthority(authority));
        }
        return result;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
