package com.csgo.trading.job;

import com.csgo.trading.vo.system.JobHandlerVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 收集代码里已经写好的定时任务类型。
 * <p>
 * Spring 启动时注入全部 {@link ScheduledJob}。这里不往数据库插任务。
 * 管理页新增时只列出还没登记进任务表的类型，登记之后才参与调度。
 * </p>
 */
@Component
public class ScheduledJobRegistry {
    private final Map<String, ScheduledJob> jobs;

    /**
     * 按类型编码收录全部任务实现。编码重复时拒绝启动，避免两个类抢同一种任务。
     * @param found 容器里的任务实现
     */
    public ScheduledJobRegistry(List<ScheduledJob> found) {
        Map<String, ScheduledJob> map = new LinkedHashMap<>();
        for (ScheduledJob job : found) {
            ScheduledJob previous = map.put(job.code(), job);
            if (previous != null) {
                throw new IllegalStateException("定时任务类型编码重复: " + job.code());
            }
        }
        this.jobs = Map.copyOf(map);
    }

    /**
     * 列出代码里有、任务表里还没有的类型，供新增登记。
     * @param registered 已经写入任务表的类型编码
     * @return 待登记类型
     */
    public List<JobHandlerVO> pending(Set<String> registered) {
        List<JobHandlerVO> list = new ArrayList<>();
        for (ScheduledJob job : jobs.values()) {
            if (registered.contains(job.code())) {
                continue;
            }
            JobHandlerVO vo = new JobHandlerVO();
            vo.setCode(job.code());
            vo.setName(job.name());
            vo.setDescription(job.description());
            vo.setDefaultCron(job.defaultCron());
            list.add(vo);
        }
        return list;
    }

    /**
     * 按类型编码取实现。还没写对应代码时给出面向页面的提示。
     * @param code 类型编码
     * @return 任务实现
     * @throws RuntimeException 代码里没有这个类型时抛出
     */
    public ScheduledJob require(String code) {
        ScheduledJob job = jobs.get(code);
        if (job == null) {
            throw new RuntimeException("请先完成该任务类型的代码，再登记");
        }
        return job;
    }

    /**
     * 执行已登记类型对应的代码。
     * @param code 任务表里的类型编码
     * @return 执行摘要
     */
    public String execute(String code) {
        return require(code).execute();
    }

    /**
     * 取类型的默认名称。代码里已经删掉该类型时退回编码。
     * @param code 类型编码
     * @return 名称
     */
    public String nameOf(String code) {
        ScheduledJob job = jobs.get(code);
        return job == null ? code : job.name();
    }
}
