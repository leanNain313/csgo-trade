package com.csgo.trading.service.system.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.dto.system.JobSaveDTO;
import com.csgo.trading.entity.system.SysScheduledJob;
import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.job.ScheduledJobRegistry;
import com.csgo.trading.mapper.system.SysScheduledJobMapper;
import com.csgo.trading.service.system.AdminJobService;
import com.csgo.trading.service.system.SysJobTaskService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.system.JobConfigVO;
import com.csgo.trading.vo.system.JobHandlerVO;
import com.fasterxml.jackson.core.type.TypeReference;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 定时任务编排实现。
 * <p>
 * 启动时把 Redis 里曾经改过的 Cron 和启停状态迁到任务表，之后只读写 {@code sys_scheduled_job}。
 * 执行时按类型编码交给 {@link ScheduledJobRegistry} 里对应的新任务代码。
 * 新增只接受代码里已有、任务表里还没有的类型，同一种类型只能登记一行。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminJobServiceImpl implements AdminJobService {
    private static final int MESSAGE_LIMIT = 2000;
    private final SysScheduledJobMapper jobMapper;
    private final ScheduledJobRegistry jobRegistry;
    private final SysJobTaskService sysJobTaskService;
    private final RedisCacheService cacheService;

    /**
     * 把旧的 Redis 任务配置合并进任务表，然后删掉 Redis 键。
     * 表里没有对应标识的配置跳过。Redis 为空或读取失败时不影响启动。
     */
    @PostConstruct
    public void migrateRedisConfig() {
        Map<String, JobConfigVO> stored;
        try {
            stored = cacheService.get(CacheKeys.ADMIN_JOBS_CONFIG, new TypeReference<Map<String, JobConfigVO>>() {
            }).orElse(Map.of());
        } catch (Exception ex) {
            log.warn("读取旧定时任务配置失败: {}", ex.getMessage());
            return;
        }
        if (stored.isEmpty()) {
            return;
        }
        int moved = 0;
        for (Map.Entry<String, JobConfigVO> entry : stored.entrySet()) {
            SysScheduledJob row = find(entry.getKey());
            JobConfigVO old = entry.getValue();
            if (row == null || old == null) {
                continue;
            }
            if (StrUtil.isNotBlank(old.getCron())) {
                row.setCron(old.getCron().trim());
            }
            row.setEnabled(old.isEnabled() ? 1 : 0);
            row.setLastRunAt(old.getLastRunAt());
            row.setLastRunStatus(old.getLastRunStatus());
            row.setLastRunMessage(clip(old.getLastRunMessage()));
            row.setUpdateTime(LocalDateTime.now());
            jobMapper.updateById(row);
            moved++;
        }
        cacheService.delete(CacheKeys.ADMIN_JOBS_CONFIG);
        log.info("已把 {} 条定时任务配置从 Redis 迁到数据库", moved);
    }

    /**
     * 按主键顺序列出任务表中的全部任务。
     * @return 任务配置列表
     */
    @Override
    public List<JobConfigVO> listJobs() {
        return jobMapper.selectList(new LambdaQueryWrapper<SysScheduledJob>()
                        .orderByAsc(SysScheduledJob::getId))
                .stream()
                .map(this::toVo)
                .toList();
    }

    /**
     * 返回代码里已写好、但任务表还没有的任务类型。
     * 已在表里的类型不会再次出现，避免把同一种任务登记成多行。
     * @return 待登记的新任务类型
     */
    @Override
    public List<JobHandlerVO> listHandlers() {
        Set<String> registered = new HashSet<>();
        for (SysScheduledJob row : jobMapper.selectList(null)) {
            if (StrUtil.isNotBlank(row.getHandler())) {
                registered.add(row.getHandler());
            }
        }
        return jobRegistry.pending(registered);
    }

    /**
     * 把一种新任务类型登记进任务表。
     * 类型必须已经有执行代码，且还没有对应的任务行。任务标识与类型编码相同。
     * @param dto 类型编码以及要保存的名称、说明和 Cron
     * @return 登记后的配置
     */
    @Override
    public JobConfigVO createJob(JobSaveDTO dto) {
        String handler = dto.getHandler().trim();
        ScheduledJob defined = jobRegistry.require(handler);
        if (findByHandler(handler) != null) {
            throw new RuntimeException("该任务类型已经登记过");
        }
        String cron = dto.getCron().trim();
        checkCron(cron);
        LocalDateTime now = LocalDateTime.now();
        SysScheduledJob row = new SysScheduledJob();
        row.setJobId(defined.code());
        row.setJobName(dto.getJobName().trim());
        row.setDescription(StrUtil.trimToNull(dto.getDescription()));
        row.setHandler(defined.code());
        row.setCron(cron);
        row.setEnabled(dto.getEnabled() == null || dto.getEnabled() ? 1 : 0);
        row.setCreateTime(now);
        row.setUpdateTime(now);
        try {
            jobMapper.insert(row);
        } catch (DuplicateKeyException ex) {
            throw new RuntimeException("该任务类型已经登记过");
        }
        return toVo(row);
    }

    /**
     * 修改 Cron 或启停状态。
     * @param jobId 任务标识
     * @param cron 新 Cron，空白则不改
     * @param enabled 启停，null 则不改
     * @return 更新后的配置
     */
    @Override
    public JobConfigVO updateJob(String jobId, String cron, Boolean enabled) {
        SysScheduledJob row = require(jobId);
        if (StrUtil.isNotBlank(cron)) {
            String next = cron.trim();
            checkCron(next);
            row.setCron(next);
        }
        if (enabled != null) {
            row.setEnabled(enabled ? 1 : 0);
        }
        row.setUpdateTime(LocalDateTime.now());
        jobMapper.updateById(row);
        return toVo(row);
    }

    /**
     * 按标识删除任务。
     * @param jobId 任务标识
     */
    @Override
    public void deleteJob(String jobId) {
        SysScheduledJob row = require(jobId);
        jobMapper.deleteById(row.getId());
    }

    /**
     * 执行任务并把结果写回该行。执行失败也落状态，不把异常再抛给调度器以外的调用方。
     * @param jobId 任务标识
     * @param triggerType 触发来源
     * @return 执行结果
     */
    @Override
    public Map<String, Object> runJob(String jobId, String triggerType) {
        SysScheduledJob row = require(jobId);
        String taskType = "MANUAL".equalsIgnoreCase(triggerType) ? "MANUAL" : "SCHEDULED";
        String creator = "MANUAL".equals(taskType)
                ? StrUtil.blankToDefault(UserContext.getUsername(), "admin")
                : "system";
        Long taskId = null;
        try {
            taskId = sysJobTaskService.create(taskType, row.getJobName(), jobId, null,
                    row.getDescription(), triggerType, null, creator);
            sysJobTaskService.markRunning(taskId);
        } catch (Exception e) {
            log.warn("任务中心落库失败 jobId={}: {}", jobId, e.getMessage());
        }
        long start = System.currentTimeMillis();
        String status = "SUCCESS";
        String message;
        try {
            message = jobRegistry.execute(row.getHandler());
        } catch (Exception e) {
            status = "FAIL";
            message = e.getMessage();
            log.error("任务执行失败 {}: {}", jobId, e.getMessage(), e);
        }
        long costMs = System.currentTimeMillis() - start;
        if (taskId != null) {
            try {
                sysJobTaskService.markFinish(taskId, "SUCCESS".equals(status), costMs,
                        "SUCCESS".equals(status) ? null : message);
            } catch (Exception e) {
                log.warn("任务中心状态更新失败 id={}: {}", taskId, e.getMessage());
            }
        }
        row.setLastRunAt(LocalDateTime.now());
        row.setLastRunStatus(status);
        row.setLastRunMessage(clip(message));
        row.setUpdateTime(row.getLastRunAt());
        jobMapper.updateById(row);
        Map<String, Object> result = new HashMap<>();
        result.put("jobId", jobId);
        result.put("triggerType", triggerType);
        result.put("status", status);
        result.put("message", message);
        result.put("config", toVo(row));
        return result;
    }

    /**
     * 调度器自己重载，这里不重复注册。
     */
    @Override
    public void rescheduleAll() {
    }

    /**
     * 按标识取任务，没有时抛出面向用户的提示。
     * @param jobId 任务标识
     * @return 任务行
     */
    private SysScheduledJob require(String jobId) {
        SysScheduledJob row = find(jobId);
        if (row == null) {
            throw new RuntimeException("任务不存在");
        }
        return row;
    }

    /**
     * 按任务标识查询一行。
     * @param jobId 任务标识
     * @return 任务，不存在时为空
     */
    private SysScheduledJob find(String jobId) {
        if (StrUtil.isBlank(jobId)) {
            return null;
        }
        return jobMapper.selectOne(new LambdaQueryWrapper<SysScheduledJob>()
                .eq(SysScheduledJob::getJobId, jobId.trim()));
    }

    /**
     * 按类型编码查询已登记的任务。一种类型最多一行。
     * @param handler 类型编码
     * @return 任务，未登记时为空
     */
    private SysScheduledJob findByHandler(String handler) {
        if (StrUtil.isBlank(handler)) {
            return null;
        }
        return jobMapper.selectOne(new LambdaQueryWrapper<SysScheduledJob>()
                .eq(SysScheduledJob::getHandler, handler.trim()));
    }

    /**
     * 校验 Cron 能被 Spring 调度器解析。
     * @param cron 表达式
     */
    private void checkCron(String cron) {
        try {
            CronExpression.parse(cron);
        } catch (Exception ex) {
            throw new RuntimeException("Cron 表达式不正确");
        }
    }

    /**
     * 截断执行结果，避免超过表字段长度。
     * @param message 原始结果
     * @return 最长 2000 字的结果
     */
    private String clip(String message) {
        if (message == null) {
            return null;
        }
        return StrUtil.sub(message, 0, MESSAGE_LIMIT);
    }

    /**
     * 把任务行转成接口视图。
     * @param row 任务行
     * @return 视图
     */
    private JobConfigVO toVo(SysScheduledJob row) {
        JobConfigVO vo = new JobConfigVO();
        vo.setJobId(row.getJobId());
        vo.setJobName(row.getJobName());
        vo.setDescription(row.getDescription());
        vo.setHandler(row.getHandler());
        vo.setHandlerName(jobRegistry.nameOf(row.getHandler()));
        vo.setCron(row.getCron());
        vo.setEnabled(row.getEnabled() != null && row.getEnabled() == 1);
        vo.setLastRunAt(row.getLastRunAt());
        vo.setLastRunStatus(row.getLastRunStatus());
        vo.setLastRunMessage(row.getLastRunMessage());
        return vo;
    }
}
