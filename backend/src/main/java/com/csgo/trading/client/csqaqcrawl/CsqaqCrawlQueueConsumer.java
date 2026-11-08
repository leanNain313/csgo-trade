package com.csgo.trading.client.csqaqcrawl;

import cn.hutool.core.util.StrUtil;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.config.properties.CsqaqCrawlProperties;
import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;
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
 * 爬取服务队列消费者：抢锁、BRPOP、漏桶、按策略执行，并回写任务中心。
 * 失败不重新入队，需要重试时走任务中心。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsqaqCrawlQueueConsumer implements ApplicationRunner {

    private final CsqaqCrawlProperties properties;
    private final CsqaqCrawlApiQueue queue;
    private final CsqaqCrawlRateLimiter rateLimiter;
    private final CsqaqCrawlApiStrategyManager strategyManager;
    private final StringRedisTemplate redisTemplate;
    private final SysJobTaskService sysJobTaskService;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final String instanceId = UUID.randomUUID().toString();
    private Thread worker;

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isQueueConsumerEnabled()) {
            log.info("爬取服务队列消费者已禁用");
            return;
        }
        worker = new Thread(this::loop, "csqaq-crawl-queue-consumer");
        worker.setDaemon(true);
        worker.start();
        log.info("爬取服务队列消费者已启动 instanceId={}", instanceId);
    }

    /**
     * 停止消费线程并释放本实例持有的锁。
     */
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
                CsqaqCrawlApiTask task = queue.dequeueBlocking();
                if (task == null) {
                    continue;
                }
                process(task);
            } catch (Exception e) {
                if (running.get()) {
                    log.warn("爬取服务消费者循环异常: {}", e.getMessage());
                    sleepQuietly(500L);
                }
            }
        }
    }

    private void process(CsqaqCrawlApiTask task) {
        String paramsJson = LogPayloadUtil.toLogJson(task.getParams());
        CsqaqCrawlStrategyEnum type;
        try {
            type = CsqaqCrawlStrategyEnum.valueOf(task.getStrategyType());
        } catch (Exception e) {
            log.error("爬取服务消费者未知策略已丢弃 requestId={} strategyType={}",
                    task.getRequestId(), task.getStrategyType());
            finishQuietly(task.getTaskRecordId(), false, 0L, "未知策略: " + task.getStrategyType());
            return;
        }
        rateLimiter.acquire();
        long start = System.currentTimeMillis();
        markRunningQuietly(task.getTaskRecordId());
        log.info("爬取服务消费者开始执行 requestId={} type={} params={}", task.getRequestId(), type, paramsJson);
        try {
            strategyManager.getStrategy(type).execute(task.getParams());
            long costMs = System.currentTimeMillis() - start;
            finishQuietly(task.getTaskRecordId(), true, costMs, null);
            log.info("爬取服务消费者执行成功 requestId={} type={} costMs={}", task.getRequestId(), type, costMs);
        } catch (Exception e) {
            long costMs = System.currentTimeMillis() - start;
            finishQuietly(task.getTaskRecordId(), false, costMs, e.getClass().getSimpleName() + ": " + e.getMessage());
            log.warn("爬取服务消费者执行失败 requestId={} type={} error={}", task.getRequestId(), type, e.getMessage());
        }
    }

    private boolean tryHoldLock() {
        String current = redisTemplate.opsForValue().get(CacheKeys.CSQAQ_CRAWL_CONSUMER_LOCK);
        if (StrUtil.equals(instanceId, current)) {
            redisTemplate.expire(CacheKeys.CSQAQ_CRAWL_CONSUMER_LOCK,
                    properties.getConsumerLockTtlSeconds(), TimeUnit.SECONDS);
            return true;
        }
        Boolean ok = redisTemplate.opsForValue().setIfAbsent(
                CacheKeys.CSQAQ_CRAWL_CONSUMER_LOCK,
                instanceId,
                properties.getConsumerLockTtlSeconds(),
                TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok);
    }

    private void releaseLock() {
        String current = redisTemplate.opsForValue().get(CacheKeys.CSQAQ_CRAWL_CONSUMER_LOCK);
        if (StrUtil.equals(instanceId, current)) {
            redisTemplate.delete(CacheKeys.CSQAQ_CRAWL_CONSUMER_LOCK);
        }
    }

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
