package com.csgo.trading.service.system;

import com.csgo.trading.vo.system.SysJobTaskVO;
import com.csgo.trading.vo.system.TaskCenterPageVO;
import com.csgo.trading.vo.system.TaskRecentVO;

import java.util.Map;

/**
 * 任务中心服务：记录手动、定时、队列三类后台任务的生命周期。
 * 生产者入队、调度器执行与管理端查询都通过本接口落库，页面只拿到视图对象。
 */
public interface SysJobTaskService {

    /**
     * 新增一条待执行任务。
     * 适用于队列入队和定时任务触发时的首次落库，状态固定为 PENDING。
     * @param taskType 任务类型 MANUAL / SCHEDULED / QUEUE
     * @param taskName 展示名称
     * @param taskKey 定时任务 jobId 或队列策略枚举名
     * @param params 执行参数，序列化为 JSON；为空时存 {@code {}}
     * @param description 任务描述
     * @param triggerType 触发来源
     * @param requestId 请求追踪 ID，可空
     * @param creator 创建人
     * @return 新记录主键
     */
    Long create(String taskType, String taskName, String taskKey, Map<String, Object> params,
                String description, String triggerType, String requestId, String creator);

    /**
     * 将任务标为执行中，并写入开始时间。
     * 消费者开工或手动任务真正执行前调用。记录不存在时更新行数为 0，不抛异常。
     * @param id 任务主键
     */
    void markRunning(Long id);

    /**
     * 将任务标为已完成或失败，并写入耗时与结束时间。
     * 失败原因超过 2000 字符时截断。成功时 errorMsg 传 null。
     * @param id 任务主键
     * @param success true 为 SUCCESS，false 为 FAIL
     * @param costMs 执行耗时，毫秒
     * @param errorMsg 失败原因，成功时为 null
     */
    void markFinish(Long id, boolean success, long costMs, String errorMsg);

    /**
     * 分页查询任务，支持状态、类型与关键字。
     * 关键字匹配任务名、描述与 taskKey。同时返回不受筛选影响的进行中数量。
     * @param status 状态，空则不过滤
     * @param taskType 类型，空则不过滤
     * @param keyword 关键字，空则不过滤
     * @param current 页码，从 1 开始
     * @param size 每页条数，最大 100
     * @return 分页视图与进行中数量
     */
    TaskCenterPageVO page(String status, String taskType, String keyword, long current, long size);

    /**
     * 查询最近任务，供右上角抽屉轮询。
     * @param limit 条数，限制在 1 到 50
     * @return 最近任务与进行中数量
     */
    TaskRecentVO recent(int limit);

    /**
     * 按主键查询任务详情。
     * @param id 任务主键
     * @return 任务视图
     * @throws RuntimeException 任务不存在
     */
    SysJobTaskVO get(Long id);

    /**
     * 删除任务。执行中的任务不允许删除，避免状态丢失。
     * @param id 任务主键
     * @throws RuntimeException 任务不存在或仍在执行
     */
    void delete(Long id);

    /**
     * 重试失败任务。
     * 队列任务按原策略重新入队并产生新记录；手动与定时任务按 jobId 再执行一次，同样产生新记录。
     * @param id 失败任务主键
     * @throws RuntimeException 任务不存在、不是失败状态，或无法再次提交
     */
    void retry(Long id);
}
