package com.csgo.trading.service.market;

import com.csgo.trading.vo.market.BroadMarketDataStatusVO;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import com.csgo.trading.vo.market.BroadMarketKlineWindowVO;
import com.csgo.trading.vo.market.BroadMarketOverviewVO;
import com.csgo.trading.vo.market.BroadMarketRefreshVO;
import com.csgo.trading.vo.market.BroadMarketTurnoverVO;

import java.time.LocalDate;
import java.util.List;

/**
 * CS2/CSGO 大盘行情业务服务。
 * <p>
 * 负责 SteamDT 网页统计、SteamDT 大盘 K 线与 CSQAQ 指数/K 线的采集入库、缓存与查询，供大盘行情页与宣传页概览使用。
 * 写路径由定时任务或管理员手动刷新触发；读路径对登录用户与白名单公开接口开放。
 * </p>
 */
public interface BroadMarketService {

    /**
     * 差量刷新大盘数据：同步 SteamDT 概览与 SteamDT 热窗口 K 线，并按周期将 CSQAQ 近期 K 线入队。
     * <p>
     * 某周期本地无数据时自动对该周期做全量 bootstrap。适用于定时任务与手动刷新。
     * SteamDT 热窗口为时 K 5 小时、日 K 3 天、周 K 14 天。
     * </p>
     * @return 刷新结果摘要（各步骤成败与完成时间）
     */
    BroadMarketRefreshVO refreshAll();

    /**
     * 全量刷新大盘数据：同步 SteamDT 概览，翻页写入 SteamDT 全部 K 线，并将 CSQAQ 各周期 K 线入队全量写入。
     * <p>
     * 适用于月度全量任务或数据修复场景，耗时显著高于差量刷新。
     * </p>
     * @return 刷新结果摘要
     */
    BroadMarketRefreshVO refreshFull();

    /**
     * 聚合最新大盘概览：SteamDT 成交指标、昨日对比及 CSQAQ 饰品指数实时行情。
     * @return 概览视图；无快照时字段可能为空，指数可能走 Redis 短缓存
     */
    BroadMarketOverviewVO getOverview();

    /**
     * 按滑动窗口查询 K 线，供前端图表分页加载。
     * <p>
     * {@code beforeMs} 为空时返回最新一段；否则返回严格早于该时间的最近一段。
     * {@code hasMore} 表示是否还能向更早时间继续拉取。
     * </p>
     * @param indexId  指数 ID，可空则使用配置默认指数；SteamDT 忽略
     * @param source   数据来源：{@code CSQAQ} 或 {@code STEAMDT}，空则 CSQAQ
     * @param period   K 线周期
     * @param limit    窗口条数，可空则用配置默认
     * @param beforeMs 翻页上界毫秒（不含），可空表示取最新窗口
     * @return 本窗口点列与是否还有更早数据
     */
    BroadMarketKlineWindowVO getKline(Long indexId, String source, String period, Integer limit, Long beforeMs);

    /**
     * 按上海时区闭区间查询已入库的 CSQAQ 大盘 K 线。
     * <p>
     * 不访问外部接口。周期只接受配置中的大盘周期。根数超过 {@code maxPoints} 时直接失败，不截断返回。
     * </p>
     * @param startDate 开始日期（含）
     * @param endDate 结束日期（含）
     * @param period K 线类型，如 {@code 1hour}、{@code 4hour}、{@code 1day}、{@code 7day}
     * @param maxPoints 允许的最大根数
     * @return 按时间升序的 K 线点
     * @throws IllegalArgumentException 日期、周期不合法或根数超限时
     */
    List<BroadMarketKlinePointVO> listCsqaqKlineByDate(LocalDate startDate, LocalDate endDate, String period, int maxPoints);

    /**
     * 按闭区间同步一个 SteamDT 周期的大盘 K 线。
     * <p>
     * 用 maxTime 翻页直到盖住区间。写入点若早于热窗口则重建该周期冷热缓存，否则只刷新热缓存。
     * </p>
     * @param period 周期：{@code 1hour}/{@code 1day}/{@code 1week}
     * @param startDate 起始日（含）
     * @param endDate 结束日（含）
     * @return 同步摘要
     * @throws IllegalArgumentException 日期或周期不合法时
     * @throws RuntimeException 上游请求或落库失败时
     */
    BroadMarketRefreshVO syncSteamDtKline(String period, LocalDate startDate, LocalDate endDate);

    /**
     * 按日期区间查询每日成交额汇总，供成交额折线图使用。
     * @param startDate 起始日（含），可空
     * @param endDate   结束日（含），可空
     * @return 按日期排序的成交额视图列表
     */
    List<BroadMarketTurnoverVO> getTurnover(LocalDate startDate, LocalDate endDate);

    /**
     * 汇总各数据源、数据集最近一次成功/尝试同步状态，并标记是否过期。
     * @return 状态列表，用于前端「正常/过期」展示
     */
    List<BroadMarketDataStatusVO> getStatuses();

    /**
     * 拉取 SteamDT 开放平台最新大盘指数并写入 Redis 短缓存。
     */
    void executeSyncIndexQuote();

    /**
     * 由 CSQAQ 队列策略同步执行：拉取指定周期 K 线并落库。
     * @param period   K 线周期
     * @param fullSync 是否全量写入
     */
    void executeSyncKline(String period, boolean fullSync);
}
