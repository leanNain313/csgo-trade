package com.csgo.trading.client.csqaqcrawl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONUtil;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.config.properties.CsqaqCrawlProperties;
import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;
import com.csgo.trading.service.system.SysJobTaskService;
import com.csgo.trading.util.LogPayloadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 爬取服务入队入口。先写任务中心 PENDING，再把记录 ID 放进 Redis 消息。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsqaqCrawlApiQueueProducer {

    private final CsqaqCrawlApiQueue queue;
    private final CsqaqCrawlProperties properties;
    private final StringRedisTemplate redisTemplate;
    private final SysJobTaskService sysJobTaskService;

    /**
     * 入队并启用短窗口去重。
     * @param type 策略
     * @param params 参数，可空
     * @return 是否真正入队
     */
    public boolean enqueue(CsqaqCrawlStrategyEnum type, Map<String, Object> params) {
        return enqueue(type, params, true);
    }

    /**
     * 入队。去重命中时不写任务中心。
     * @param type 策略
     * @param params 参数
     * @param useDedup 是否去重
     * @return 是否真正入队
     */
    public boolean enqueue(CsqaqCrawlStrategyEnum type, Map<String, Object> params, boolean useDedup) {
        if (type == null) {
            throw new IllegalArgumentException("爬取服务策略类型不能为空");
        }
        Map<String, Object> safeParams = params == null ? Collections.emptyMap() : new HashMap<>(params);
        String paramsJson = LogPayloadUtil.toLogJson(safeParams);
        if (useDedup && !tryDedup(type, safeParams)) {
            log.info("爬取服务入队去重跳过 type={} params={}", type, paramsJson);
            return false;
        }
        CsqaqCrawlApiTask task = new CsqaqCrawlApiTask();
        task.setRequestId(IdUtil.fastSimpleUUID());
        task.setStrategyType(type.name());
        task.setParams(safeParams);
        task.setCreatedAt(System.currentTimeMillis());
        Long taskId = null;
        try {
            taskId = sysJobTaskService.create("QUEUE", type.getDescription(), type.name(),
                    safeParams, "爬取服务消息队列任务", "QUEUE", task.getRequestId(), "system");
            task.setTaskRecordId(taskId);
        } catch (Exception e) {
            log.warn("任务中心落库失败 requestId={}: {}", task.getRequestId(), e.getMessage());
        }
        try {
            queue.enqueue(task);
        } catch (RuntimeException e) {
            if (taskId != null) {
                try {
                    sysJobTaskService.markFinish(taskId, false, 0L, e.getMessage());
                } catch (Exception ex) {
                    log.warn("任务中心状态更新失败 id={}: {}", taskId, ex.getMessage());
                }
            }
            throw e;
        }
        log.info("爬取服务入队成功 requestId={} type={} params={}", task.getRequestId(), type, paramsJson);
        return true;
    }

    private boolean tryDedup(CsqaqCrawlStrategyEnum type, Map<String, Object> params) {
        int seconds = properties.getEnqueueDedupSeconds();
        if (seconds <= 0) {
            return true;
        }
        String digest = DigestUtil.md5Hex(type.name() + "|" + JSONUtil.toJsonStr(params));
        String key = CacheKeys.csqaqCrawlEnqueueDedup(digest);
        Boolean ok = redisTemplate.opsForValue().setIfAbsent(key, "1", seconds, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok);
    }
}
