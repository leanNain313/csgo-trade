package com.csgo.trading.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.util.HashMap;
import java.util.Map;

/**
 * Spring Security 无状态配置：BCrypt、方法级 {@code @PreAuthorize}。
 * <p>
 * 登录 JWT 与开放平台令牌都在 MVC 拦截器里校验。授权过滤器早于拦截器执行，
 * 如果这里仍要求 {@code /api/**} 已登录，拦截器还没写入 SecurityContext 就会被 401 挡掉。
 * 因此过滤器链全部放行，受保护接口由 {@link com.csgo.trading.security.JwtAuthInterceptor} 拒绝匿名请求。
 * Knife4j 的 {@code /doc.html} 用 iframe 加载文档，frame 策略设为同源，避免页面空白。
 * </p>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final ObjectMapper objectMapper;

    /**
     * 密码编码器，登录和注册共用。
     * @return BCrypt 编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * 认证管理器，供登录流程使用。
     * @param configuration Spring Security 认证配置
     * @return 认证管理器
     * @throws Exception 容器无法创建认证管理器时
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * 关闭 CSRF 和会话。接口鉴权不在这条过滤器链上完成。
     * @param http 安全配置
     * @return 过滤器链
     * @throws Exception 配置失败时
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler()))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }

    /**
     * 过滤器链上的未认证入口。登录拦截器会直接写 401，这里留给仍抛出认证异常的场景。
     * @return 401 JSON 入口
     */
    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> {
            response.setStatus(401);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
            Map<String, Object> body = new HashMap<>();
            body.put("code", 401);
            body.put("message", "未登录或登录已过期");
            body.put("data", null);
            response.getWriter().write(objectMapper.writeValueAsString(body));
        };
    }

    /**
     * 方法安全拒绝访问时的 403。{@code @PreAuthorize} 若被全局异常处理吃掉，则不会走到这里。
     * @return 403 JSON 处理器
     */
    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            response.setStatus(403);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
            Map<String, Object> body = new HashMap<>();
            body.put("code", 403);
            body.put("message", "无权限访问，需要管理员角色");
            body.put("data", null);
            response.getWriter().write(objectMapper.writeValueAsString(body));
        };
    }
}
