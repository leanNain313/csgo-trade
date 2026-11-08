package com.csgo.trading.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson JSON 序列化全局配置类。
 * 统一 LocalDateTime 的读写格式为 {@code yyyy-MM-dd HH:mm:ss}，禁用时间戳输出。
 * 反序列化时忽略未知字段，增强前后端 API 契约的容错能力。
 */
@Configuration
public class JacksonConfig {

    private static final String DATE_TIME_FORMAT = "yyyy-MM-dd HH:mm:ss";

    /**
     * 构建自定义的 {@link Jackson2ObjectMapperBuilder}，注册 Java 8 时间模块。
     * 为 {@link LocalDateTime} 配置统一的序列化与反序列化格式器。
     * 关闭日期时间戳模式及未知属性反序列化失败，避免前端字段增减导致接口报错。
     * @return 预配置完毕的 Jackson2ObjectMapperBuilder
     */
    @Bean
    public Jackson2ObjectMapperBuilder jackson2ObjectMapperBuilder() {
        Jackson2ObjectMapperBuilder builder = new Jackson2ObjectMapperBuilder();

        // 配置日期时间格式
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(DATE_TIME_FORMAT);

        JavaTimeModule javaTimeModule = new JavaTimeModule();
        javaTimeModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(dateTimeFormatter));
        javaTimeModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(dateTimeFormatter));

        builder.modules(javaTimeModule);
        builder.featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        builder.featuresToDisable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        return builder;
    }

    /**
     * 创建全局主 {@link ObjectMapper} Bean，供 Spring MVC 与业务层 JSON 处理共用。
     * 标记 {@code @Primary} 确保在有多个 ObjectMapper 时优先注入本实例。
     * 被拦截器错误响应、Redis 缓存序列化及 CSQAQ API 响应解析等模块依赖。
     * @param builder 由 {@link #jackson2ObjectMapperBuilder()} 提供的预配置构建器
     * @return 全局统一的 ObjectMapper 实例
     */
    @Bean
    @Primary
    public ObjectMapper objectMapper(Jackson2ObjectMapperBuilder builder) {
        return builder.build();
    }
}
