package com.csgo.trading.service.system;

import com.csgo.trading.dto.system.JobSaveDTO;
import com.csgo.trading.vo.system.JobConfigVO;
import com.csgo.trading.vo.system.JobHandlerVO;

import java.util.List;
import java.util.Map;

/**
 * 管理后台定时任务编排。
 * <p>
 * 任务清单来自表 {@code sys_scheduled_job}。执行时按行里的 handler 找到已注册的逻辑。
 * 新增、修改、删除都写这张表，调度器再按最新配置重新注册。
 * </p>
 */
public interface AdminJobService {
    /**
     * 列出全部定时任务及最近一次执行结果。
     * 数据来自任务表，按主键顺序返回。
     * @return 任务配置列表
     */
    List<JobConfigVO> listJobs();

    /**
     * 列出代码里已写好、任务表里还没有的任务类型。
     * 新增时只能从这里选，用来登记全新类型，不能再登记已经在表里的类型。
     * @return 待登记的新任务类型
     */
    List<JobHandlerVO> listHandlers();

    /**
     * 登记一种新的定时任务类型。
     * 类型编码必须已有执行代码，且任务表里还没有这一行。Cron 必须能被调度器解析。
     * @param dto 类型编码、名称、说明、Cron 和是否启用
     * @return 登记后的任务配置
     * @throws RuntimeException 类型已登记、代码不存在或 Cron 不合法时抛出
     */
    JobConfigVO createJob(JobSaveDTO dto);

    /**
     * 更新指定任务的 Cron 或启用状态。
     * @param jobId 任务标识
     * @param cron 新的 Cron，空白则保持原值
     * @param enabled 是否启用，null 则保持原值
     * @return 更新后的配置
     * @throws RuntimeException 任务不存在或 Cron 不合法时抛出
     */
    JobConfigVO updateJob(String jobId, String cron, Boolean enabled);

    /**
     * 删除一条定时任务。删除后不再参与调度。
     * @param jobId 任务标识
     * @throws RuntimeException 任务不存在时抛出
     */
    void deleteJob(String jobId);

    /**
     * 立即执行指定任务，并把结果写回任务表。
     * @param jobId 任务标识
     * @param triggerType 触发来源，MANUAL 或 SCHEDULED
     * @return 含 status、message、config 的结果
     * @throws RuntimeException 任务不存在时抛出
     */
    Map<String, Object> runJob(String jobId, String triggerType);

    /**
     * 重新调度全部定时任务。实际注册由调度器完成，这里不做事。
     */
    void rescheduleAll();
}
