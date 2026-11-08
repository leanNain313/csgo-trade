package com.csgo.trading.config;

import com.csgo.trading.security.JwtAuthInterceptor;
import com.csgo.trading.security.OpenApiAuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Spring MVC Web 层配置。
 * <p>
 * 注册登录拦截器和开放平台拦截器，并保留 CORS。
 * 哪些 {@code /api} 必须登录由 {@link JwtAuthInterceptor} 判断。
 * </p>
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
    private final JwtAuthInterceptor jwtAuthInterceptor;
    private final OpenApiAuthInterceptor openApiAuthInterceptor;

    /**
     * 开放平台拦截器只挂在 {@code /api/open/**}，顺序靠前。
     * 它返回 false 时不再进入登录拦截器。登录拦截器覆盖其余请求。
     * @param registry 拦截器注册表
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(openApiAuthInterceptor).addPathPatterns("/api/open/**").order(0);
        registry.addInterceptor(jwtAuthInterceptor).addPathPatterns("/**").order(1);
    }

    /**
     * 浏览器跨域，与安全配置里的 CORS 一起生效。
     * @param registry CORS 注册表
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}
