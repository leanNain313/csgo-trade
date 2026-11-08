package com.csgo.trading.client.csqaq;

import cn.hutool.core.util.IdUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONUtil;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.config.properties.CsqaqProperties;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.service.system.SysJobTaskService;
import com.csgo.trading.util.LogPayloadUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * CSQAQ 任务生产者：业务侧唯一入队入口。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsqaqApiQueueProducer {

    private final CsqaqApiQueue queue;
    private final CsqaqProperties properties;
    private final StringRedisTemplate redisTemplate;
    private final SysJobTaskService sysJobTaskService;

    /**
     * 异步入队一条 CSQAQ 任务（fire-and-forget）。
     * @param type   策略枚举
     * @param params 执行参数，可空
     * @return 是否真正入队；短窗口去重命中时返回 false
     */
    public boolean enqueue(CsqaqApiStrategyEnum type, Map<String, Object> params) {
        return enqueue(type, params, true);
    }

    /**
     * 异步入队。先落一条 PENDING 任务，再把记录 ID 写入队列消息，供消费者回写状态。
     * @param type       策略枚举
     * @param params     执行参数
     * @param useDedup   是否启用短窗口去重
     * @return 是否真正入队
     */
    public boolean enqueue(CsqaqApiStrategyEnum type, Map<String, Object> params, boolean useDedup) {
        return submit(type, params, useDedup, false) != null;
    }

    /**
     * 一组任务一次性插到队列最前，保持入参顺序。不走短窗口去重。
     * @param type 策略枚举
     * @param paramsList 按期望执行顺序排列的参数
     * @return 与入参顺序一致的请求追踪 ID
     */
    public List<String> enqueueFirstAll(CsqaqApiStrategyEnum type, List<Map<String, Object>> paramsList) {
        if (type == null) {
            throw new IllegalArgumentException("CSQAQ 策略类型不能为空");
        }
        if (paramsList == null || paramsList.isEmpty()) {
            return List.of();
        }
        List<CsqaqApiTask> tasks = new ArrayList<>();
        for (Map<String, Object> params : paramsList) {
            tasks.add(createTask(type, params, true));
        }
        try {
            queue.enqueueFirstAll(tasks);
        } catch (RuntimeException e) {
            for (CsqaqApiTask task : tasks) {
                markEnqueueFail(task.getTaskRecordId(), e);
            }
            throw e;
        }
        List<String> requestIds = new ArrayList<>();
        for (CsqaqApiTask task : tasks) {
            log.info("CSQAQ 生产者入队成功 requestId={} type={} beanName={} priority=true createdAt={} params={}",
                    task.getRequestId(), type, type.getBeanName(), task.getCreatedAt(),
                    LogPayloadUtil.toLogJson(task.getParams()));
            requestIds.add(task.getRequestId());
        }
        return requestIds;
    }

    /**
     * 轮询插队任务的执行结果。
     * @param requestId 入队返回的追踪 ID
     * @param timeoutMs 最长等待毫秒
     * @return SUCCESS、FAIL；超时返回 null
     */
    public String awaitResult(String requestId, long timeoutMs) {
        String key = CacheKeys.csqaqAwait(requestId);
        long deadline = System.currentTimeMillis() + Math.max(1L, timeoutMs);
        while (System.currentTimeMillis() < deadline) {
            String value = redisTemplate.opsForValue().get(key);
            if (value != null && !value.isBlank()) {
                return value;
            }
            try {
                Thread.sleep(200L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("市价刷新已中断");
            }
        }
        return null;
    }

    private CsqaqApiTask submit(CsqaqApiStrategyEnum type, Map<String, Object> params, boolean useDedup, boolean first) {
        if (type == null) {
            throw new IllegalArgumentException("CSQAQ 策略类型不能为空");
        }
        Map<String, Object> safeParams = params == null ? Collections.emptyMap() : new HashMap<>(params);
        String paramsJson = LogPayloadUtil.toLogJson(safeParams);
        if (useDedup && !tryDedup(type, safeParams)) {
            log.info("CSQAQ 生产者入队去重跳过 type={} beanName={} params={}",
                    type, type.getBeanName(), paramsJson);
            return null;
        }
        CsqaqApiTask task = createTask(type, safeParams, first);
        try {
            if (first) {
                queue.enqueueFirst(task);
            } else {
                queue.enqueue(task);
            }
        } catch (RuntimeException e) {
            markEnqueueFail(task.getTaskRecordId(), e);
            throw e;
        }
        log.info("CSQAQ 生产者入队成功 requestId={} type={} beanName={} priority={} createdAt={} params={}",
                task.getRequestId(), type, type.getBeanName(), first, task.getCreatedAt(), paramsJson);
        return task;
    }

    private CsqaqApiTask createTask(CsqaqApiStrategyEnum type, Map<String, Object> params, boolean first) {
        Map<String, Object> safeParams = params == null ? Collections.emptyMap() : new HashMap<>(params);
        CsqaqApiTask task = new CsqaqApiTask();
        task.setRequestId(IdUtil.fastSimpleUUID());
        task.setStrategyType(type.name());
        task.setParams(safeParams);
        task.setCreatedAt(System.currentTimeMillis());
        task.setAwaitResult(first);
        try {
            Long taskId = sysJobTaskService.create("QUEUE", type.getDescription(), type.name(),
                    safeParams, first ? "CSQAQ插队任务" : "CSQAQ消息队列任务", "QUEUE", task.getRequestId(), "system");
            task.setTaskRecordId(taskId);
        } catch (Exception e) {
            log.warn("任务中心落库失败 requestId={}: {}", task.getRequestId(), e.getMessage());
        }
        return task;
    }

    private void markEnqueueFail(Long taskId, RuntimeException e) {
        if (taskId == null) {
            return;
        }
        try {
            sysJobTaskService.markFinish(taskId, false, 0L, e.getMessage());
        } catch (Exception ex) {
            log.warn("任务中心状态更新失败 id={}: {}", taskId, ex.getMessage());
        }
    }

    private boolean tryDedup(CsqaqApiStrategyEnum type, Map<String, Object> params) {
        int seconds = properties.getEnqueueDedupSeconds();
        if (seconds <= 0) {
            return true;
        }
        String digest = DigestUtil.md5Hex(type.name() + "|" + JSONUtil.toJsonStr(params));
        String key = CacheKeys.csqaqEnqueueDedup(digest);
        Boolean ok = redisTemplate.opsForValue().setIfAbsent(key, "1", seconds, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok);
    }
}
