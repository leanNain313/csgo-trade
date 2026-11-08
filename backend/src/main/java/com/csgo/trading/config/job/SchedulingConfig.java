package com.csgo.trading.config.job;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Spring 定时任务调度配置类。
 * 启用 {@code @Scheduled} 注解支持，并注册自定义 {@link TaskScheduler} Bean。
 * 调度器由 {@link DynamicJobScheduler} 统一管理，供后台可配置的 Cron 任务使用。
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {

    /**
     * 注册全局 {@link TaskScheduler} Bean，供动态任务调度器注入。
     * 实际创建逻辑委托给 {@link DynamicJobScheduler#taskSchedulerBean()}，使用独立线程池。
     * 线程池大小为 2，线程名前缀为 admin-job-，避免与 Spring 默认单线程调度器竞争。
     * @return 已初始化的 TaskScheduler 实例
     */
    @Bean
    public TaskScheduler taskScheduler() {
        return DynamicJobScheduler.taskSchedulerBean();
    }
}
