package com.csgo.trading.mapper.market;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.market.BroadMarketKline;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 大盘 K 线数据访问层，映射表 {@code broad_market_kline} 至 {@link BroadMarketKline}。
 * <p>
 * 继承 {@link BaseMapper} 提供标准 CRUD；查询点列与批量 upsert 由 XML/注解 SQL 实现。
 * 典型由 {@link com.csgo.trading.service.market.impl.BroadMarketServiceImpl} 注入调用。
 * </p>
 */
@Mapper
public interface BroadMarketKlineMapper extends BaseMapper<BroadMarketKline> {

    /**
     * 按来源、指数与周期查询 K 线点，映射为前端 VO。
     * @param source  数据来源，如 CSQAQ、STEAMDT
     * @param indexId 指数 ID，SteamDT 大盘为 0
     * @param period  周期
     * @param limit   最大条数，可空；有值时取时间升序的前 N 根
     * @return K 线点列表
     */
    List<BroadMarketKlinePointVO> selectPoints(@Param("source") String source,
                                               @Param("indexId") Long indexId,
                                               @Param("period") String period,
                                               @Param("limit") Integer limit);

    /**
     * 查询某个时间点（含）之后的 K 线，用于刷新热缓存。
     * @param source  数据来源
     * @param indexId 指数 ID
     * @param period  周期
     * @param fromMs  起始毫秒（含）
     * @return 按时间升序的点
     */
    List<BroadMarketKlinePointVO> selectPointsFrom(@Param("source") String source,
                                                   @Param("indexId") Long indexId,
                                                   @Param("period") String period,
                                                   @Param("fromMs") long fromMs);

    /**
     * 查询开区间 (afterMs, beforeMs) 内的 K 线，用于把滑出热窗口的点追加进冷缓存。
     * @param source   数据来源
     * @param indexId  指数 ID
     * @param period   周期
     * @param afterMs  下界（不含）
     * @param beforeMs 上界（不含）
     * @return 按时间升序的点
     */
    List<BroadMarketKlinePointVO> selectPointsBetween(@Param("source") String source,
                                                      @Param("indexId") Long indexId,
                                                      @Param("period") String period,
                                                      @Param("afterMs") long afterMs,
                                                      @Param("beforeMs") long beforeMs);

    /**
     * 按闭区间查询 K 线，结果按时间升序，最多 {@code limit} 根。
     * 开放接口用多查 1 根来判断是否超出上限，避免把超长区间整段装进内存。
     * @param source 数据来源
     * @param indexId 指数 ID
     * @param period 周期
     * @param startMs 起始毫秒（含）
     * @param endMs 结束毫秒（含）
     * @param limit 最大条数
     * @return K 线点
     */
    List<BroadMarketKlinePointVO> selectPointsInRange(@Param("source") String source,
                                                       @Param("indexId") Long indexId,
                                                       @Param("period") String period,
                                                       @Param("startMs") long startMs,
                                                       @Param("endMs") long endMs,
                                                       @Param("limit") int limit);

    /**
     * 取最新 {@code limit} 根 K 线，结果按时间升序。
     * @param source  数据来源
     * @param indexId 指数 ID
     * @param period  周期
     * @param limit   条数上限
     * @return K 线点列表
     */
    List<BroadMarketKlinePointVO> selectLatestWindow(@Param("source") String source,
                                                     @Param("indexId") Long indexId,
                                                     @Param("period") String period,
                                                     @Param("limit") int limit);

    /**
     * 取严格早于 {@code beforeMs} 的最近 {@code limit} 根 K 线，结果按时间升序。
     * @param source   数据来源
     * @param indexId  指数 ID
     * @param period   周期
     * @param beforeMs 上界毫秒（不含）
     * @param limit    条数上限
     * @return K 线点列表
     */
    List<BroadMarketKlinePointVO> selectBeforeWindow(@Param("source") String source,
                                                     @Param("indexId") Long indexId,
                                                     @Param("period") String period,
                                                     @Param("beforeMs") long beforeMs,
                                                     @Param("limit") int limit);

    /**
     * 是否存在早于指定时间的 K 线，用于判断 forward 是否还有更多。
     * @param source  数据来源
     * @param indexId 指数 ID
     * @param period  周期
     * @param beforeMs 时间毫秒（不含）
     * @return 存在返回 1，否则 0
     */
    Integer existsBefore(@Param("source") String source,
                         @Param("indexId") Long indexId,
                         @Param("period") String period,
                         @Param("beforeMs") long beforeMs);

    /**
     * 单条 upsert（按业务唯一键冲突更新）。
     * @param record K 线实体
     */
    void upsert(BroadMarketKline record);

    /**
     * 批量 upsert，减少远程 DB 往返。
     * @param list 待写入列表，不可为空集合
     */
    void upsertBatch(@Param("list") List<BroadMarketKline> list);

    /**
     * 统计某来源、指数、周期已有点数，用于判断是否需要全量 bootstrap。
     * @param source  数据来源
     * @param indexId 指数 ID
     * @param period  周期
     * @return 行数
     */
    Long countByIndexPeriod(@Param("source") String source,
                            @Param("indexId") Long indexId,
                            @Param("period") String period);
}
