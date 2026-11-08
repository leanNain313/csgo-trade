package com.csgo.trading.service.system.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.client.csqaq.CsqaqApiQueueProducer;
import com.csgo.trading.client.csqaqcrawl.CsqaqCrawlApiQueueProducer;
import com.csgo.trading.entity.system.SysJobTask;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.enums.CsqaqCrawlStrategyEnum;
import com.csgo.trading.mapper.system.SysJobTaskMapper;
import com.csgo.trading.service.system.AdminJobService;
import com.csgo.trading.service.system.SysJobTaskService;
import com.csgo.trading.service.system.ThirdPartyApiService;
import com.csgo.trading.vo.system.SysJobTaskVO;
import com.csgo.trading.vo.system.TaskCenterPageVO;
import com.csgo.trading.vo.system.TaskRecentVO;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 任务中心服务实现，负责任务落库、状态流转、分页查询与失败重试。
 * 队列重试按任务标识分发到官方 CSQAQ 或爬取服务队列，探活重试委托 {@link ThirdPartyApiService}，定时任务重试委托 {@link AdminJobService}。依赖延迟注入以避免循环依赖。
 */
@Service
public class SysJobTaskServiceImpl implements SysJobTaskService {

    private static final int ERROR_LIMIT = 2000;
    private final SysJobTaskMapper mapper;
    private final AdminJobService adminJobService;
    private final CsqaqApiQueueProducer csqaqApiQueueProducer;
    private final CsqaqCrawlApiQueueProducer csqaqCrawlApiQueueProducer;
    private final ThirdPartyApiService thirdPartyApiService;

    /**
     * @param mapper 任务表访问
     * @param adminJobService 定时任务执行，延迟注入
     * @param csqaqApiQueueProducer 官方队列入队，延迟注入
     * @param csqaqCrawlApiQueueProducer 爬取队列入队，延迟注入
     * @param thirdPartyApiService 第三方探活重试，延迟注入
     */
    public SysJobTaskServiceImpl(SysJobTaskMapper mapper,
                                 @Lazy AdminJobService adminJobService,
                                 @Lazy CsqaqApiQueueProducer csqaqApiQueueProducer,
                                 @Lazy CsqaqCrawlApiQueueProducer csqaqCrawlApiQueueProducer,
                                 @Lazy ThirdPartyApiService thirdPartyApiService) {
        this.mapper = mapper;
        this.adminJobService = adminJobService;
        this.csqaqApiQueueProducer = csqaqApiQueueProducer;
        this.csqaqCrawlApiQueueProducer = csqaqCrawlApiQueueProducer;
        this.thirdPartyApiService = thirdPartyApiService;
    }

    /**
     * 插入 PENDING 记录。参数使用 Hutool 序列化为 JSON。
     * @param taskType 任务类型
     * @param taskName 任务名称
     * @param taskKey 任务标识
     * @param params 执行参数
     * @param description 描述
     * @param triggerType 触发来源
     * @param requestId 追踪 ID
     * @param creator 创建人
     * @return 主键
     */
    @Override
    public Long create(String taskType, String taskName, String taskKey, Map<String, Object> params,
                       String description, String triggerType, String requestId, String creator) {
        LocalDateTime now = LocalDateTime.now();
        SysJobTask task = new SysJobTask();
        task.setTaskType(taskType);
        task.setTaskName(taskName);
        task.setTaskKey(taskKey);
        task.setStatus("PENDING");
        task.setContent(params == null ? "{}" : JSONUtil.toJsonStr(params));
        task.setDescription(description);
        task.setTriggerType(triggerType);
        task.setRequestId(requestId);
        task.setCreator(creator);
        task.setCreateTime(now);
        task.setUpdateTime(now);
        mapper.insert(task);
        return task.getId();
    }

    /**
     * 更新为 RUNNING 并记录开始时间。
     * @param id 任务主键
     */
    @Override
    public void markRunning(Long id) {
        if (id == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        SysJobTask task = new SysJobTask();
        task.setId(id);
        task.setStatus("RUNNING");
        task.setStartTime(now);
        task.setUpdateTime(now);
        mapper.updateById(task);
    }

    /**
     * 更新为 SUCCESS 或 FAIL，写入耗时与结束时间。
     * @param id 任务主键
     * @param success 是否成功
     * @param costMs 耗时毫秒
     * @param errorMsg 失败原因
     */
    @Override
    public void markFinish(Long id, boolean success, long costMs, String errorMsg) {
        if (id == null) {
            return;
        }
        SysJobTask task = new SysJobTask();
        task.setId(id);
        task.setStatus(success ? "SUCCESS" : "FAIL");
        task.setCostMs(costMs);
        task.setErrorMsg(limitError(errorMsg));
        task.setEndTime(LocalDateTime.now());
        task.setUpdateTime(LocalDateTime.now());
        mapper.updateById(task);
    }

    /**
     * 按状态、类型、关键字分页，并附带进行中数量。
     * @param status 状态
     * @param taskType 类型
     * @param keyword 关键字
     * @param current 页码
     * @param size 每页条数
     * @return 分页视图
     */
    @Override
    public TaskCenterPageVO page(String status, String taskType, String keyword, long current, long size) {
        long pageNo = Math.max(current, 1);
        long pageSize = Math.min(Math.max(size, 1), 100);
        LambdaQueryWrapper<SysJobTask> wrapper = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(status)) {
            wrapper.eq(SysJobTask::getStatus, status);
        }
        if (StrUtil.isNotBlank(taskType)) {
            wrapper.eq(SysJobTask::getTaskType, taskType);
        }
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.and(w -> w.like(SysJobTask::getTaskName, keyword)
                    .or().like(SysJobTask::getDescription, keyword)
                    .or().like(SysJobTask::getTaskKey, keyword));
        }
        wrapper.orderByDesc(SysJobTask::getId);
        Page<SysJobTask> result = mapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        TaskCenterPageVO vo = new TaskCenterPageVO();
        vo.setRecords(toVoList(result.getRecords()));
        vo.setTotal(result.getTotal());
        vo.setCurrent(result.getCurrent());
        vo.setSize(result.getSize());
        vo.setRunningCount(countActive());
        return vo;
    }

    /**
     * 取最近若干条任务及进行中数量。
     * @param limit 条数
     * @return 抽屉数据
     */
    @Override
    public TaskRecentVO recent(int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        List<SysJobTask> records = mapper.selectPage(new Page<>(1, safeLimit),
                new LambdaQueryWrapper<SysJobTask>().orderByDesc(SysJobTask::getId)).getRecords();
        TaskRecentVO vo = new TaskRecentVO();
        vo.setRecords(toVoList(records));
        vo.setRunningCount(countActive());
        return vo;
    }

    /**
     * 查询详情，不存在时抛出业务异常。
     * @param id 任务主键
     * @return 任务视图
     */
    @Override
    public SysJobTaskVO get(Long id) {
        return toVo(require(id));
    }

    /**
     * 删除非执行中任务。
     * @param id 任务主键
     */
    @Override
    public void delete(Long id) {
        SysJobTask task = require(id);
        if ("RUNNING".equals(task.getStatus())) {
            throw new RuntimeException("执行中的任务不能删除");
        }
        mapper.deleteById(id);
    }

    /**
     * 失败任务重新提交。官方队列与爬取队列关闭去重后入队；探活任务按编码再测一次；定时任务按手动方式再跑一次。
     * @param id 失败任务主键
     */
    @Override
    public void retry(Long id) {
        SysJobTask task = require(id);
        if (!"FAIL".equals(task.getStatus())) {
            throw new RuntimeException("仅失败任务可以重试");
        }
        if ("QUEUE".equals(task.getTaskType())) {
            Map<String, Object> params = parseContent(task.getContent());
            if (isCsqaqStrategy(task.getTaskKey())) {
                boolean queued = csqaqApiQueueProducer.enqueue(
                        CsqaqApiStrategyEnum.valueOf(task.getTaskKey()), params, false);
                if (!queued) {
                    throw new RuntimeException("任务未重新入队");
                }
                return;
            }
            if (isCrawlStrategy(task.getTaskKey())) {
                boolean queued = csqaqCrawlApiQueueProducer.enqueue(
                        CsqaqCrawlStrategyEnum.valueOf(task.getTaskKey()), params, false);
                if (!queued) {
                    throw new RuntimeException("任务未重新入队");
                }
                return;
            }
            throw new RuntimeException("队列任务策略无效，无法重试");
        }
        if ("PROBE".equals(task.getTaskType())) {
            thirdPartyApiService.submitTest(task.getTaskKey());
            return;
        }
        if ("MANUAL".equals(task.getTaskType()) || "SCHEDULED".equals(task.getTaskType())) {
            if (StrUtil.isBlank(task.getTaskKey())) {
                throw new RuntimeException("任务标识缺失，无法重试");
            }
            Map<String, Object> result = adminJobService.runJob(task.getTaskKey(), "MANUAL");
            if (!"SUCCESS".equals(String.valueOf(result.get("status")))) {
                throw new RuntimeException(StrUtil.blankToDefault(String.valueOf(result.get("message")), "重试执行失败"));
            }
            return;
        }
        throw new RuntimeException("不支持的任务类型");
    }

    /**
     * 统计待执行与执行中的任务数，供徽标使用。
     * @return 进行中数量
     */
    private long countActive() {
        Long count = mapper.selectCount(new LambdaQueryWrapper<SysJobTask>()
                .in(SysJobTask::getStatus, List.of("PENDING", "RUNNING")));
        return count == null ? 0L : count;
    }

    /**
     * 读取任务，不存在时抛出面向用户的异常。
     * @param id 任务主键
     * @return 实体
     */
    private SysJobTask require(Long id) {
        SysJobTask task = id == null ? null : mapper.selectById(id);
        if (task == null) {
            throw new RuntimeException("任务不存在");
        }
        return task;
    }

    /**
     * @param taskKey 任务标识
     * @return 是否为官方 CSQAQ 队列策略
     */
    private boolean isCsqaqStrategy(String taskKey) {
        if (StrUtil.isBlank(taskKey)) {
            return false;
        }
        try {
            CsqaqApiStrategyEnum.valueOf(taskKey);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * @param taskKey 任务标识
     * @return 是否为爬取服务队列策略
     */
    private boolean isCrawlStrategy(String taskKey) {
        if (StrUtil.isBlank(taskKey)) {
            return false;
        }
        try {
            CsqaqCrawlStrategyEnum.valueOf(taskKey);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * 将任务内容 JSON 还原为参数 Map。
     * @param content 任务内容
     * @return 参数，空内容返回空 Map
     */
    private Map<String, Object> parseContent(String content) {
        if (StrUtil.isBlank(content)) {
            return new HashMap<>();
        }
        try {
            JSONObject obj = JSONUtil.parseObj(content);
            Map<String, Object> params = new HashMap<>();
            for (String key : obj.keySet()) {
                params.put(key, obj.get(key));
            }
            return params;
        } catch (Exception e) {
            throw new RuntimeException("任务参数无法解析，不能重试");
        }
    }

    /**
     * 截断过长的失败原因，避免超出字段长度。
     * @param errorMsg 原始错误
     * @return 不超过 2000 字符的文本
     */
    private String limitError(String errorMsg) {
        if (errorMsg == null || errorMsg.length() <= ERROR_LIMIT) {
            return errorMsg;
        }
        return errorMsg.substring(0, ERROR_LIMIT);
    }

    /**
     * 实体转视图。
     * @param task 实体
     * @return 视图
     */
    private SysJobTaskVO toVo(SysJobTask task) {
        return BeanUtil.copyProperties(task, SysJobTaskVO.class);
    }

    /**
     * 实体列表转视图列表。
     * @param tasks 实体列表
     * @return 视图列表
     */
    private List<SysJobTaskVO> toVoList(List<SysJobTask> tasks) {
        return tasks.stream().map(this::toVo).collect(Collectors.toList());
    }
}
