package com.csgo.trading.client.csqaq;

import cn.hutool.core.util.StrUtil;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.config.properties.CsqaqProperties;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.service.system.SysJobTaskService;
import com.csgo.trading.util.LogPayloadUtil;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * CSQAQ Redis 队列消费者：BRPOP → 漏桶 → 按枚举策略执行。
 * 执行失败直接丢弃，不重试、不重新入队。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsqaqQueueConsumer implements ApplicationRunner {

    private final CsqaqProperties properties;
    private final CsqaqApiQueue queue;
    private final CsqaqRateLimiter rateLimiter;
    private final CsqaqApiStrategyManager strategyManager;
    private final StringRedisTemplate redisTemplate;
    private final SysJobTaskService sysJobTaskService;

    private final AtomicBoolean running = new AtomicBoolean(true);
    private final String instanceId = UUID.randomUUID().toString();
    private Thread worker;

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isQueueConsumerEnabled()) {
            log.info("CSQAQ 队列消费者已禁用");
            return;
        }
        worker = new Thread(this::loop, "csqaq-queue-consumer");
        worker.setDaemon(true);
        worker.start();
        log.info("CSQAQ 队列消费者已启动 instanceId={}", instanceId);
    }

    @PreDestroy
    public void shutdown() {
        running.set(false);
        if (worker != null) {
            worker.interrupt();
        }
        releaseLock();
    }

    private void loop() {
        while (running.get()) {
            try {
                if (!tryHoldLock()) {
                    sleepQuietly(1000L);
                    continue;
                }
                CsqaqApiTask task = queue.dequeueBlocking();
                if (task == null) {
                    continue;
                }
                process(task);
            } catch (Exception e) {
                if (running.get()) {
                    log.warn("CSQAQ 消费者循环异常: {}", e.getMessage());
                    sleepQuietly(500L);
                }
            }
        }
    }

    private void process(CsqaqApiTask task) {
        boolean success = false;
        try {
            String paramsJson = LogPayloadUtil.toLogJson(task.getParams());
            CsqaqApiStrategyEnum type;
            try {
                type = CsqaqApiStrategyEnum.valueOf(task.getStrategyType());
            } catch (Exception e) {
                log.error("CSQAQ 消费者未知策略已丢弃 requestId={} strategyType={} params={}",
                        task.getRequestId(), task.getStrategyType(), paramsJson);
                finishQuietly(task.getTaskRecordId(), false, 0L, "未知策略: " + task.getStrategyType());
                return;
            }
            long waitMs = Math.max(0L, System.currentTimeMillis() - task.getCreatedAt());
            rateLimiter.acquire();
            long start = System.currentTimeMillis();
            markRunningQuietly(task.getTaskRecordId());
            log.info("CSQAQ 消费者开始执行 requestId={} type={} beanName={} createdAt={} waitMs={} params={}",
                    task.getRequestId(), type, type.getBeanName(), task.getCreatedAt(), waitMs, paramsJson);
            try {
                strategyManager.getStrategy(type).execute(task.getParams());
                long costMs = System.currentTimeMillis() - start;
                finishQuietly(task.getTaskRecordId(), true, costMs, null);
                success = true;
                log.info("CSQAQ 消费者执行成功 requestId={} type={} beanName={} status=SUCCESS costMs={} params={}",
                        task.getRequestId(), type, type.getBeanName(), costMs, paramsJson);
            } catch (Exception e) {
                long costMs = System.currentTimeMillis() - start;
                finishQuietly(task.getTaskRecordId(), false, costMs, e.getClass().getSimpleName() + ": " + e.getMessage());
                log.warn("CSQAQ 消费者执行失败已丢弃 requestId={} type={} beanName={} status=FAIL costMs={} errorType={} error={} params={}",
                        task.getRequestId(), type, type.getBeanName(), costMs,
                        e.getClass().getSimpleName(), e.getMessage(), paramsJson);
            }
        } finally {
            notifyAwait(task, success);
        }
    }

    /**
     * 插队任务执行结束后写入 Redis，唤醒正在等待的刷新请求。
     * @param task 队列任务
     * @param success 是否执行成功
     */
    private void notifyAwait(CsqaqApiTask task, boolean success) {
        if (task == null || !task.isAwaitResult() || task.getRequestId() == null || task.getRequestId().isBlank()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(CacheKeys.csqaqAwait(task.getRequestId()),
                    success ? "SUCCESS" : "FAIL", 2, TimeUnit.MINUTES);
        } catch (Exception e) {
            log.warn("CSQAQ 等待结果回写失败 requestId={}: {}", task.getRequestId(), e.getMessage());
        }
    }

    private boolean tryHoldLock() {
        String current = redisTemplate.opsForValue().get(CacheKeys.CSQAQ_CONSUMER_LOCK);
        if (StrUtil.equals(instanceId, current)) {
            redisTemplate.expire(CacheKeys.CSQAQ_CONSUMER_LOCK,
                    properties.getConsumerLockTtlSeconds(), TimeUnit.SECONDS);
            return true;
        }
        Boolean ok = redisTemplate.opsForValue().setIfAbsent(
                CacheKeys.CSQAQ_CONSUMER_LOCK,
                instanceId,
                properties.getConsumerLockTtlSeconds(),
                TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok);
    }

    private void releaseLock() {
        String current = redisTemplate.opsForValue().get(CacheKeys.CSQAQ_CONSUMER_LOCK);
        if (StrUtil.equals(instanceId, current)) {
            redisTemplate.delete(CacheKeys.CSQAQ_CONSUMER_LOCK);
        }
    }

    /**
     * 回写执行中状态。落库失败只记日志，不打断队列消费。
     * @param taskId 任务中心主键，为空则跳过
     */
    private void markRunningQuietly(Long taskId) {
        if (taskId == null) {
            return;
        }
        try {
            sysJobTaskService.markRunning(taskId);
        } catch (Exception e) {
            log.warn("任务中心状态更新失败 id={}: {}", taskId, e.getMessage());
        }
    }

    /**
     * 回写完成或失败。落库失败只记日志。
     * @param taskId 任务中心主键
     * @param success 是否成功
     * @param costMs 耗时毫秒
     * @param errorMsg 失败原因
     */
    private void finishQuietly(Long taskId, boolean success, long costMs, String errorMsg) {
        if (taskId == null) {
            return;
        }
        try {
            sysJobTaskService.markFinish(taskId, success, costMs, errorMsg);
        } catch (Exception e) {
            log.warn("任务中心状态更新失败 id={}: {}", taskId, e.getMessage());
        }
    }

    private void sleepQuietly(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
