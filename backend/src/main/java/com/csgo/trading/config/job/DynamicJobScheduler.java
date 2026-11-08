package com.csgo.trading.config.job;

import com.csgo.trading.service.system.AdminJobService;
import com.csgo.trading.vo.system.JobConfigVO;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronTrigger;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;

/**
 * 动态定时任务调度器，支持运行时按数据库配置注册、取消与全量重载 Cron 任务。
 * 管理盈亏快照、目录缓存预热、库存浮盈采样等后台任务的调度生命周期。
 * 任务配置变更后调用 {@link #rescheduleAll()} 即可热更新，无需重启应用。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DynamicJobScheduler {

    private final AdminJobService adminJobService;
    private final TaskScheduler taskScheduler;
    private final Map<String, ScheduledFuture<?>> futures = new ConcurrentHashMap<>();

    /**
     * 应用启动完成后自动加载并注册所有已启用的定时任务。
     * 由 {@link PostConstruct} 触发，在 Spring 容器初始化完毕后执行一次全量调度。
     * 从 {@link AdminJobService} 读取任务配置，按 Cron 表达式注册到线程池。
     */
    @PostConstruct
    public void init() {
        rescheduleAll();
    }

    /**
     * 应用关闭前取消所有已注册的定时任务并释放线程资源。
     * 由 {@link PreDestroy} 触发，以非中断方式（{@code cancel(false)}）等待正在执行的任务完成。
     * 清空 futures 映射，防止容器销毁后仍有残留调度引用。
     */
    @PreDestroy
    public void destroy() {
        futures.values().forEach(f -> f.cancel(false));
        futures.clear();
    }

    /**
     * 全量重载定时任务：取消现有调度后按最新配置重新注册。
     * 遍历 {@link AdminJobService#listJobs()} 返回的任务列表，跳过未启用的任务。
     * 每个任务以 jobId 为键存入 futures 映射，便于后续单独取消或替换。
     * Cron 表达式解析失败时记录错误日志但不影响其他任务的注册。
     */
    public void rescheduleAll() {
        futures.values().forEach(f -> f.cancel(false));
        futures.clear();
        List<JobConfigVO> jobs = adminJobService.listJobs();
        for (JobConfigVO job : jobs) {
            if (!job.isEnabled()) {
                continue;
            }
            try {
                ScheduledFuture<?> future = taskScheduler.schedule(
                        () -> adminJobService.runJob(job.getJobId(), "SCHEDULED"),
                        new CronTrigger(job.getCron())
                );
                futures.put(job.getJobId(), future);
                log.info("已注册定时任务: {} cron={}", job.getJobId(), job.getCron());
            } catch (Exception e) {
                log.error("注册定时任务失败 {}: {}", job.getJobId(), e.getMessage());
            }
        }
    }

    /**
     * 创建专用于后台管理任务的线程池调度器 Bean 工厂方法。
     * 线程池大小设为 4，便于关注饰品各周期差量与其它后台任务并行，互不堵住调度线程。
     * 线程名前缀 admin-job- 便于在日志和线程 dump 中快速定位定时任务线程。
     * @return 已初始化的 ThreadPoolTaskScheduler 实例
     */
    public static TaskScheduler taskSchedulerBean() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(4);
        scheduler.setThreadNamePrefix("admin-job-");
        scheduler.initialize();
        return scheduler;
    }
}
