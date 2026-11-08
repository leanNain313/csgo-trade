package com.csgo.trading.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.time.Duration;

/**
 * Redis 与 HTTP 客户端基础设施配置类。
 * 注册 {@link StringRedisTemplate} 供缓存服务使用，以及 {@link RestTemplate} 供外部 API 调用。
 * 键值均使用 UTF-8 字符串序列化，与 {@link com.csgo.trading.cache.RedisCacheService} 的 JSON 存储策略一致。
 */
@Configuration
public class RedisConfig {

    /**
     * 创建并配置 {@link StringRedisTemplate} Bean，用于 Redis 字符串键值操作。
     * 绑定 Spring 自动配置的 {@link RedisConnectionFactory}，键和值均使用 UTF-8 编码的字符串序列化器。
     * 该模板是 {@link com.csgo.trading.cache.RedisCacheService} 的底层依赖，负责目录缓存、盈亏快照等数据的读写。
     * @param factory Spring Boot 自动注入的 Redis 连接工厂
     * @return 配置完毕的 StringRedisTemplate 实例
     */
    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory factory) {
        StringRedisTemplate template = new StringRedisTemplate();
        template.setConnectionFactory(factory);
        template.setKeySerializer(StringRedisSerializer.UTF_8);
        template.setValueSerializer(StringRedisSerializer.UTF_8);
        return template;
    }

    /**
     * 创建默认的 {@link RestTemplate} Bean，用于调用 CSQAQ 等外部 HTTP 接口。
     * 未配置自定义超时与连接池，适用于低频的管理员任务与价格同步场景。
     * 被 {@link com.csgo.trading.client.csqaq.CsqaqApiClient} 及 IP 归属地服务注入使用。
     * @return 可直接使用的 RestTemplate 实例
     */
    @Bean
    public RestTemplate restTemplate(@Value("${csqaq.request-timeout-ms:10000}") int timeoutMs) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));
        return new RestTemplate(requestFactory);
    }
}
