package com.csgo.trading.service.market;

import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import com.csgo.trading.vo.market.BroadMarketKlineWindowVO;
import com.csgo.trading.vo.market.ItemKlineTrendVO;
import com.csgo.trading.vo.monitor.PlatformWatchItemVO;
import com.csgo.trading.vo.monitor.PlatformWatchManualSyncVO;
import com.csgo.trading.vo.monitor.PlatformWatchUserVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 平台关注饰品的 K 线：按 good_id 分表存储。
 * 时 K 差量入队爬取；4 小时、日 K、周 K 由各自定时任务按窗口用时 K 聚合。
 * 库里还没有该饰品时 K 时全量入队；已经有 K 线时只做差量。移除关注不删除 K 线。
 */
public interface ItemKlineService {
    /**
     * 读取某饰品最新一段 K 线。表由该 good_id 的磨损决定。
     * @param goodId 饰品 good_id
     * @param period 周期，空则日 K
     * @param limit 条数，空则 300，最大 1000
     * @param beforeMs 只取早于该毫秒的数据，空则取最新一段
     * @return 按时间升序的窗口；最早一根之前还有数据时 hasMore 为 true
     */
    BroadMarketKlineWindowVO window(Integer goodId, String period, Integer limit, Long beforeMs);

    /**
     * 按日期闭区间读取某饰品已落库的 K 线。不触发爬取。
     * good_id 必须存在于饰品目录。周期为 {@code 1hour}、{@code 4hour}、{@code 1day}、{@code 1week}。
     * 根数超过 {@code maxPoints} 时失败，不截断。
     * @param goodId 饰品 good_id
     * @param startDate 开始日期（含）
     * @param endDate 结束日期（含）
     * @param period K 线类型
     * @param maxPoints 允许的最大根数
     * @return 按时间升序的 K 线点
     */
    List<BroadMarketKlinePointVO> listByDate(Integer goodId, LocalDate startDate, LocalDate endDate, String period, int maxPoints);

    /**
     * 批量读取日 K 收盘价走势。结果缓存 5 分钟。
     * @param goodIds 饰品 good_id
     * @return 每个 good_id 一段收盘价
     */
    List<ItemKlineTrendVO> trends(List<Integer> goodIds);

    /**
     * 对平台已关注饰品执行单一周期的差量。
     * 时 K 只把抓取任务入队；4 小时、日 K、周 K 按差量窗口用已入库时 K 聚合后 upsert。
     * 单个饰品失败不影响其余饰品，全部结束后若有失败则抛出摘要。
     * @param period 1hour、4hour、1day 或 1week
     * @return 入队或聚合摘要
     */
    String runWatchedDelta(String period);

    /**
     * 对指定饰品做四个周期的差量入队。只处理传入的 good_id。
     * @param goodIds 勾选的饰品 good_id
     * @return 实际入队条数
     */
    int enqueueDelta(List<Integer> goodIds);

    /**
     * 对指定饰品做四个周期的全量入队。只处理传入的 good_id。
     * @param goodIds 勾选的饰品 good_id
     * @return 实际入队条数
     */
    int enqueueFull(List<Integer> goodIds);

    /**
     * 把页面粘贴或上传的 JSON 写入指定饰品的一个周期。不请求爬取服务。
     * 只接受小时、日、周。点位按上海时区对齐到周期起点后 upsert。
     * @param goodId 饰品 good_id
     * @param period 1hour、1day 或 1week
     * @param payload 含 data 数组的 JSON 文本，点字段为 t、o、c、h、l、v
     * @return 写入条数
     */
    PlatformWatchManualSyncVO importManual(Integer goodId, String period, String payload);

    /**
     * 饰品加入关注后入队同步。
     * 对应磨损分表里已经有时 K 时只入队差量，没有时 K 才入队全量。
     * 关注被移除后 K 线仍留在库里，所以再次加入走差量。
     * @param goodId 饰品 good_id
     */
    void enqueueOnJoin(Integer goodId);

    /**
     * 平台关注列表：监控表按 good_id 去重，并联饰品目录。
     * @param userId 只看该用户关注的饰品，可空
     * @param keyword 中文名或英文名，可空
     * @param categoryIds 逗号分隔的分类 ID，命中自身或下级，多个为或；可空
     * @return 关注饰品
     */
    List<PlatformWatchItemVO> listPlatformWatch(Long userId, String keyword, String categoryIds);

    /**
     * 出现过关注记录的用户，供控制台筛选。
     * @return 用户 id 与用户名
     */
    List<PlatformWatchUserVO> listWatchUsers();
}
