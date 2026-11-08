package com.csgo.trading.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 3 文档。
 * <p>
 * 页面地址为 {@code /doc.html}。除登录、注册、发验证码、重置密码外，
 * 调试接口时在文档右上角 Authorize 填入登录返回的 JWT，请求头为 {@code Authorization: Bearer {token}}。
 * </p>
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "Bearer";

    /**
     * 文档标题、统一响应说明，以及全局 JWT 认证方案。
     * @return OpenAPI 描述
     */
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("CSGO 饰品交易接口")
                        .description("统一响应为 Result：code 为 200 表示成功，业务数据在 data。需要登录的接口携带 Authorization: Bearer {token}。")
                        .version("2026.10.23"))
                .addSecurityItem(new SecurityRequirement().addList(BEARER))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .name(BEARER)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .in(SecurityScheme.In.HEADER)
                        .description("登录接口返回的 token，不要带 Bearer 前缀")));
    }
}
