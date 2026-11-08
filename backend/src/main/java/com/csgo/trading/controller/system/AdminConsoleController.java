package com.csgo.trading.controller.system;

import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.cache.CacheKeys;
import com.csgo.trading.cache.RedisCacheService;
import com.csgo.trading.client.csqaq.CsqaqApiQueueProducer;
import com.csgo.trading.common.Result;
import com.csgo.trading.config.job.DynamicJobScheduler;
import com.csgo.trading.constant.PermissionCodes;
import com.csgo.trading.dto.system.JobSaveDTO;
import com.csgo.trading.enums.CsqaqApiStrategyEnum;
import com.csgo.trading.service.item.CatalogCacheService;
import com.csgo.trading.service.system.AdminJobService;
import com.csgo.trading.service.trade.DailyProfitCacheService;
import com.csgo.trading.service.trade.UnrealizedDailyCacheService;
import com.csgo.trading.vo.system.CacheStatusVO;
import com.csgo.trading.vo.system.JobConfigVO;
import com.csgo.trading.vo.system.JobHandlerVO;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;


/**
 * 系统管理控制台接口控制器。
 * <p>
 * 面向管理员提供运维级能力，包括：CSQAQ 外部 API 的 IP 绑定、各类业务缓存的查询/刷新/清理、
 * 定时任务的配置与手动触发等。所有接口统一挂载在 {@code /api/admin} 路径下。
 * </p>
 * <p>
 * 权限要求：类级别标注 ，调用方必须持有管理员身份，否则请求将被拦截。
 * 本控制器方法未使用 {@code @OperationLog} 或 {@code @AuthLog}，操作行为由服务层或调度器自行记录。
 * </p>
 */
@Tag(name = "系统控制台", description = "缓存、定时任务与 CSQAQ 绑定")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@CrossOrigin
@RequirePermission({PermissionCodes.SYSTEM_CACHE, PermissionCodes.SYSTEM_JOB})
public class AdminConsoleController {

    private final CatalogCacheService catalogCacheService;
    private final DailyProfitCacheService dailyProfitCacheService;
    private final UnrealizedDailyCacheService unrealizedDailyCacheService;
    private final AdminJobService adminJobService;
    private final DynamicJobScheduler dynamicJobScheduler;
    private final CsqaqApiQueueProducer csqaqApiQueueProducer;
    private final RedisCacheService cacheService;

    /**
     * 将本机公网 IP 绑定到 CSQAQ 外部 API 白名单（异步入队）。
     * <p>
     * 适用场景：部署环境变更、IP 变动或首次接入 CSQAQ 行情接口时，由管理员手动触发绑定。
     * 处理流程：入队 {@link CsqaqApiStrategyEnum#BIND_IP}，立即返回；结果写入 Redis
     * {@link CacheKeys#CSQAQ_BIND_IP_LAST}，可再次调用本接口查看最近结果。
     * </p>
     * @return 统一响应，含 queued 标记及最近一次绑定结果（若有）
     */
    @Operation(summary = "将本机公网 IP 绑定到 CSQAQ 外部 API 白名单（异步入队）")
    @PostMapping("/csqaq/bind-ip")
    public Result<Map<String, Object>> bindCsqaqIp() {
        csqaqApiQueueProducer.enqueue(CsqaqApiStrategyEnum.BIND_IP, Map.of());
        Map<String, Object> data = new HashMap<>();
        data.put("queued", true);
        data.put("message", "绑定任务已进入后台中");
        cacheService.get(CacheKeys.CSQAQ_BIND_IP_LAST, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {})
                .ifPresent(last -> data.put("lastResult", last));
        return Result.success(data);
    }

    /**
     * 查询系统内所有业务缓存的运行状态快照。
     * <p>
     * 适用场景：管理后台「缓存监控」页面，用于判断目录缓存、盈亏日历缓存、浮盈日历缓存
     * 是否已加载、条目数量、TTL 及最近刷新时间等。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>依次从目录缓存服务、盈亏日历缓存服务、浮盈日历缓存服务拉取状态列表；</li>
     *   <li>合并为单一列表后返回。</li>
     * </ol>
     * </p>
     * <p>
     * 日志：无额外操作日志注解。
     * </p>
     * @return 统一响应 {@link Result}，{@code data} 为 {@link CacheStatusVO} 列表，
     *         每项包含 {@code cacheType}（缓存类型）、{@code cacheKey}、{@code loaded}（是否已加载）、
     *         {@code itemCount}（条目数）、{@code ttlSeconds}（剩余 TTL 秒数）、
     *         {@code lastRefreshAt}（最近刷新时间）及 {@code description}（可读描述）
     */
    @Operation(summary = "查询系统内所有业务缓存的运行状态快照")
    @GetMapping("/cache/status")
    public Result<List<CacheStatusVO>> cacheStatus() {
        List<CacheStatusVO> list = new ArrayList<>();
        list.addAll(catalogCacheService.getCacheStatusList());
        list.addAll(dailyProfitCacheService.getCacheStatusList());
        list.addAll(unrealizedDailyCacheService.getCacheStatusList());
        return Result.success(list);
    }

    /**
     * 按类型刷新（重建）指定业务缓存。
     * <p>
     * 适用场景：数据不一致、手动纠错或上线后需要立即生效最新统计结果时，由管理员触发缓存重建。
     * 支持单独刷新某一类缓存，也可一次性刷新全部。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>根据 {@code cacheType} 路由到对应缓存服务；</li>
     *   <li>{@code profit}：重建盈亏日历缓存；{@code unrealized}：重建浮盈日历缓存；</li>
     *   <li>{@code all}：刷新目录缓存（分类+饰品目录）并同时重建盈亏与浮盈日历缓存；</li>
     *   <li>其他值（如 {@code category}、{@code market}、{@code catalog}）：交由目录缓存服务处理；</li>
     *   <li>附加目录缓存元信息 {@code meta} 后返回操作摘要。</li>
     * </ol>
     * </p>
     * <p>
     * 日志：无额外操作日志注解。
     * </p>
     * @param cacheType 缓存类型标识，路径变量，不可为空。合法取值：
     *                  {@code profit}（盈亏日历）、{@code unrealized}（浮盈日历）、
     *                  {@code all}（全部）、{@code category}（分类树）、
     *                  {@code market}（饰品目录）、{@code catalog}（目录缓存全集）。
     *                  传入目录服务不支持的值将抛出 {@code IllegalArgumentException}
     * @return 统一响应 {@link Result}，{@code data} 为 {@code Map<String, Object>}，
     *         包含 {@code message} 或 {@code profitMessage}/{@code unrealizedMessage} 等人类可读提示，
     *         以及 {@code meta}（目录缓存元数据，含版本号、刷新时间等）
     */
    @Operation(summary = "按类型刷新（重建）指定业务缓存")
    @PostMapping("/cache/refresh/{cacheType}")
    public Result<Map<String, Object>> refreshCache(@Parameter(description = "缓存类型标识，路径变量，不可为空") @PathVariable String cacheType) {
        Map<String, Object> result = new HashMap<>();
        if ("profit".equals(cacheType)) {
            dailyProfitCacheService.rebuildAll();
            result.put("message", "盈亏日历缓存已重建");
        } else if ("unrealized".equals(cacheType)) {
            unrealizedDailyCacheService.rebuildAll();
            result.put("message", "浮盈日历缓存已重建");
        } else if ("all".equals(cacheType)) {
            result.putAll(catalogCacheService.refresh("all"));
            dailyProfitCacheService.rebuildAll();
            unrealizedDailyCacheService.rebuildAll();
            result.put("profitMessage", "盈亏日历缓存已重建");
            result.put("unrealizedMessage", "浮盈日历缓存已重建");
        } else {
            result.putAll(catalogCacheService.refresh(cacheType));
        }
        result.put("meta", catalogCacheService.getMeta());
        return Result.success(result);
    }

    /**
     * 按类型清空指定业务缓存。
     * <p>
     * 适用场景：排查缓存污染、释放内存或强制下次请求回源数据库时，由管理员手动清空缓存。
     * 清空后相关统计与目录查询将重新从持久层加载。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>根据 {@code cacheType} 判断清空范围；</li>
     *   <li>{@code profit}：清空盈亏日历缓存；{@code unrealized}：清空浮盈日历缓存；</li>
     *   <li>{@code all}：清空目录、盈亏、浮盈全部缓存；</li>
     *   <li>其他值：清空目录缓存（分类与饰品目录）；</li>
     *   <li>返回各服务产生的清空结果摘要。</li>
     * </ol>
     * </p>
     * <p>
     * 日志：无额外操作日志注解。
     * </p>
     * @param cacheType 缓存类型标识，路径变量，不可为空。合法取值：
     *                  {@code profit}、{@code unrealized}、{@code all}，
     *                  或其他表示仅清空目录缓存的类型值
     * @return 统一响应 {@link Result}，{@code data} 为 {@code Map<String, Object>}，
     *         包含 {@code message} 及/或各缓存服务返回的清空统计字段（如清除条目数）
     */
    @Operation(summary = "按类型清空指定业务缓存")
    @DeleteMapping("/cache/clear/{cacheType}")
    public Result<Map<String, Object>> clearCache(@Parameter(description = "缓存类型标识，路径变量，不可为空") @PathVariable String cacheType) {
        Map<String, Object> result = new HashMap<>();
        if ("profit".equals(cacheType)) {
            result.putAll(dailyProfitCacheService.clear());
        } else if ("unrealized".equals(cacheType)) {
            result.putAll(unrealizedDailyCacheService.clear());
        } else if ("all".equals(cacheType)) {
            catalogCacheService.clearAll();
            dailyProfitCacheService.clear();
            unrealizedDailyCacheService.clear();
            result.put("message", "全部缓存已清空");
        } else {
            catalogCacheService.clearAll();
            result.put("message", "目录缓存已清空");
        }
        return Result.success(result);
    }

    /**
     * 查询系统中所有可配置的定时任务列表。
     * <p>
     * 适用场景：管理后台「定时任务」页面，展示各任务的 Cron 表达式、启用状态、
     * 上次执行结果及下次预计执行时间等，供管理员审阅与调整。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>调用 {@link AdminJobService#listJobs()} 从任务表读取任务定义；</li>
     *   <li>附带运行时状态（最近执行时间、状态、消息）后返回。</li>
     * </ol>
     * </p>
     * <p>
     * 日志：无额外操作日志注解。
     * </p>
     * @return 统一响应 {@link Result}，{@code data} 为 {@link JobConfigVO} 列表，
     *         每项包含 {@code jobId}、{@code jobName}、{@code description}、{@code cron}、
     *         {@code enabled}、{@code lastRunAt}、{@code lastRunStatus}、
     *         {@code lastRunMessage}、{@code nextRunHint}
     */
    @Operation(summary = "查询系统中所有可配置的定时任务列表")
    @GetMapping("/jobs")
    public Result<List<JobConfigVO>> listJobs() {
        return Result.success(adminJobService.listJobs());
    }

    /**
     * 列出代码里已写好、还没进入任务表的新任务类型。
     * 已登记过的类型不会出现在这里。
     * @return 待登记的类型编码、默认名称、说明和 Cron
     */
    @Operation(summary = "列出可选的定时任务执行逻辑")
    @GetMapping("/jobs/handlers")
    public Result<List<JobHandlerVO>> listJobHandlers() {
        return Result.success(adminJobService.listHandlers());
    }

    /**
     * 登记一种新的定时任务类型。
     * 只能登记代码里已经实现、任务表里还没有的类型。写入后立即按这行 Cron 调度。
     * @param dto 类型编码、名称、说明和 Cron
     * @return 登记后的任务配置
     */
    @Operation(summary = "新增定时任务")
    @PostMapping("/jobs")
    public Result<JobConfigVO> createJob(@Valid @RequestBody JobSaveDTO dto) {
        JobConfigVO config = adminJobService.createJob(dto);
        dynamicJobScheduler.rescheduleAll();
        return Result.success(config);
    }

    /**
     * 删除一条定时任务，并让调度器按剩余任务重新注册。
     * @param jobId 任务标识
     * @return 删除结果说明
     */
    @Operation(summary = "删除定时任务")
    @DeleteMapping("/jobs/{jobId}")
    public Result<String> deleteJob(@Parameter(description = "任务标识") @PathVariable String jobId) {
        adminJobService.deleteJob(jobId);
        dynamicJobScheduler.rescheduleAll();
        return Result.success("已删除");
    }

    /**
     * 更新指定定时任务的 Cron 表达式或启用状态。
     * <p>
     * 适用场景：管理员需要调整任务执行频率（如目录同步从每小时改为每天）或临时禁用某任务时调用。
     * 更新成功后调度器会立即重新加载全部任务计划。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>根据 {@code jobId} 定位任务配置；</li>
     *   <li>将请求体中的 Cron 与启用标志持久化；</li>
     *   <li>调用 {@link DynamicJobScheduler#rescheduleAll()} 使新配置即时生效；</li>
     *   <li>返回更新后的任务配置快照。</li>
     * </ol>
     * </p>
     * <p>
     * 日志：无额外操作日志注解。
     * </p>
     * @param jobId 任务唯一标识，路径变量，不可为空，须与 {@link JobConfigVO#getJobId()} 一致
     * @param dto   任务更新请求体，包含 {@code cron}（标准 Cron 表达式，可为 null 表示不修改）
     *              与 {@code enabled}（是否启用，可为 null 表示不修改）
     * @return 统一响应 {@link Result}，{@code data} 为更新后的 {@link JobConfigVO}，
     *         反映最新的 Cron、启用状态及执行历史字段
     */
    @Operation(summary = "更新指定定时任务的 Cron 表达式或启用状态")
    @PutMapping("/jobs/{jobId}")
    public Result<JobConfigVO> updateJob(@Parameter(description = "任务唯一标识，路径变量，不可为空，须与 {@link JobConfigVO#getJobId()} 一致") @PathVariable String jobId, @RequestBody JobUpdateDTO dto) {
        JobConfigVO config = adminJobService.updateJob(jobId, dto.getCron(), dto.getEnabled());
        dynamicJobScheduler.rescheduleAll();
        return Result.success(config);
    }

    /**
     * 立即手动触发指定定时任务执行一次。
     * <p>
     * 适用场景：无需等待 Cron 调度、需要立刻同步目录或刷新价格等场景，
     * 由管理员在后台点击「立即执行」时调用。触发来源标记为 {@code MANUAL} 以区别于自动调度。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>根据 {@code jobId} 查找对应任务处理器；</li>
     *   <li>以 {@code MANUAL} 触发方式同步执行任务逻辑；</li>
     *   <li>返回执行结果摘要（成功/失败、耗时、消息等）。</li>
     * </ol>
     * </p>
     * <p>
     * 日志：无额外操作日志注解；任务执行详情由 {@link AdminJobService} 记录。
     * </p>
     * @param jobId 任务唯一标识，路径变量，不可为空，须为已注册的有效任务 ID
     * @return 统一响应 {@link Result}，{@code data} 为 {@code Map<String, Object>}，
     *         包含执行状态、耗时、错误信息（如有）及任务自定义的统计字段
     */
    @Operation(summary = "立即手动触发指定定时任务执行一次")
    @PostMapping("/jobs/{jobId}/run")
    public Result<Map<String, Object>> runJob(@Parameter(description = "任务唯一标识，路径变量，不可为空，须为已注册的有效任务 ID") @PathVariable String jobId) {
        return Result.success(adminJobService.runJob(jobId, "MANUAL"));
    }

    /**
     * 定时任务更新请求体（内部 DTO）。
     * <p>
     * 用于 {@link #updateJob(String, JobUpdateDTO)} 接口，承载管理员提交的任务配置变更字段。
     * 各字段均为可选，为 null 时表示保持原值不变。
     * </p>
     */
    @Data
    @Schema(description = "定时任务更新请求体（内部 DTO）")
    public static class JobUpdateDTO {
        /** 新的 Cron 表达式，遵循 Spring/Quartz 标准格式，如 {@code "0 0 * * * ?"} */
        @Schema(description = "新的 Cron 表达式，遵循 Spring/Quartz 标准格式，如 \"0 0 * * * ?\"")
        private String cron;
        /** 是否启用该任务，{@code true} 启用，{@code false} 禁用 */
        @Schema(description = "是否启用该任务，true 启用，false 禁用")
        private Boolean enabled;
    }
}
