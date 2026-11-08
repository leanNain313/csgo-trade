package com.csgo.trading.client.csqaq;

import com.csgo.trading.config.properties.CsqaqProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.lettuce.core.RedisCommandTimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * CSQAQ Redis List 队列：生产者 LPUSH，消费者 BRPOP。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsqaqApiQueue {

    private final StringRedisTemplate redisTemplate;
    private final CsqaqProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * 将任务推入队列左侧，与 BRPOP 组成先进先出。
     * @param task 任务
     */
    public void enqueue(CsqaqApiTask task) {
        push(task, false);
    }

    /**
     * 插到队列最前：写入右侧，下一次 BRPOP 优先弹出。
     * @param task 任务
     */
    public void enqueueFirst(CsqaqApiTask task) {
        push(task, true);
    }

    /**
     * 一组任务一次性插到队列最前，并保持列表原有顺序先被消费。
     * @param tasks 按期望执行顺序排列的任务
     */
    public void enqueueFirstAll(List<CsqaqApiTask> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return;
        }
        try {
            List<String> jsons = new ArrayList<>();
            for (int i = tasks.size() - 1; i >= 0; i--) {
                jsons.add(objectMapper.writeValueAsString(tasks.get(i)));
            }
            redisTemplate.opsForList().rightPushAll(properties.getQueueKey(), jsons);
        } catch (Exception e) {
            throw new IllegalStateException("CSQAQ 任务入队失败: " + e.getMessage(), e);
        }
    }

    private void push(CsqaqApiTask task, boolean first) {
        try {
            String json = objectMapper.writeValueAsString(task);
            if (first) {
                redisTemplate.opsForList().rightPush(properties.getQueueKey(), json);
            } else {
                redisTemplate.opsForList().leftPush(properties.getQueueKey(), json);
            }
        } catch (Exception e) {
            throw new IllegalStateException("CSQAQ 任务入队失败: " + e.getMessage(), e);
        }
    }

    /**
     * 阻塞从队列右侧弹出一条任务；空队列或阻塞超时返回 null（属正常情况）。
     * @return 任务或 null
     */
    public CsqaqApiTask dequeueBlocking() {
        try {
            String json = redisTemplate.opsForList().rightPop(
                    properties.getQueueKey(),
                    Duration.ofSeconds(Math.max(1, properties.getQueueBrpopTimeoutSeconds())));
            if (json == null || json.isBlank()) {
                return null;
            }
            return objectMapper.readValue(json, CsqaqApiTask.class);
        } catch (Exception e) {
            if (isBlockingTimeout(e)) {
                // 空队列等到客户端/命令超时，视为无消息，不打 WARN 刷屏
                return null;
            }
            log.warn("CSQAQ 出队失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * @return 当前队列长度（监控用）
     */
    public long size() {
        Long size = redisTemplate.opsForList().size(properties.getQueueKey());
        return size == null ? 0L : size;
    }

    private boolean isBlockingTimeout(Throwable e) {
        Throwable cur = e;
        while (cur != null) {
            if (cur instanceof RedisCommandTimeoutException
                    || cur instanceof java.util.concurrent.TimeoutException) {
                return true;
            }
            if (cur instanceof RedisSystemException) {
                String msg = cur.getMessage();
                if (msg != null && msg.toLowerCase().contains("timed out")) {
                    return true;
                }
            }
            String msg = cur.getMessage();
            if (msg != null && msg.toLowerCase().contains("timed out")) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }
}
