package com.csgo.trading.client.csqaqcrawl;

import com.csgo.trading.config.properties.CsqaqCrawlProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.lettuce.core.RedisCommandTimeoutException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 爬取服务 Redis List 队列。生产者 LPUSH，消费者 BRPOP，与官方 CSQAQ 队列隔离。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CsqaqCrawlApiQueue {

    private final StringRedisTemplate redisTemplate;
    private final CsqaqCrawlProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * 将任务推入队列左侧。
     * @param task 任务消息
     */
    public void enqueue(CsqaqCrawlApiTask task) {
        try {
            String json = objectMapper.writeValueAsString(task);
            redisTemplate.opsForList().leftPush(properties.getQueueKey(), json);
        } catch (Exception e) {
            throw new IllegalStateException("爬取服务任务入队失败: " + e.getMessage(), e);
        }
    }

    /**
     * 阻塞弹出一条任务。空队列或阻塞超时返回 null。
     * @return 任务或 null
     */
    public CsqaqCrawlApiTask dequeueBlocking() {
        try {
            String json = redisTemplate.opsForList().rightPop(
                    properties.getQueueKey(),
                    Duration.ofSeconds(Math.max(1, properties.getQueueBrpopTimeoutSeconds())));
            if (json == null || json.isBlank()) {
                return null;
            }
            return objectMapper.readValue(json, CsqaqCrawlApiTask.class);
        } catch (Exception e) {
            if (isBlockingTimeout(e)) {
                return null;
            }
            log.warn("爬取服务出队失败: {}", e.getMessage());
            return null;
        }
    }

    private boolean isBlockingTimeout(Throwable e) {
        Throwable cur = e;
        while (cur != null) {
            if (cur instanceof RedisCommandTimeoutException || cur instanceof java.util.concurrent.TimeoutException) {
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
