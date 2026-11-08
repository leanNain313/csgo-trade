package com.csgo.trading.mapper.market;

import com.csgo.trading.entity.market.ItemKline;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 饰品 K 线数据访问。表名只能来自 {@link com.csgo.trading.enums.ItemKlineTable}，禁止把请求参数拼进表名。
 */
public interface ItemKlineMapper {

    /**
     * 按 good_id、周期、时间 upsert 一批点。
     * @param table 白名单表名
     * @param list K 线点
     * @return 影响行数
     */
    int upsertBatch(@Param("table") String table, @Param("list") List<ItemKline> list);

    /**
     * 取某饰品某周期最新一段 K 线，结果按时间升序。
     * @param table 白名单表名
     * @param goodId 饰品 good_id
     * @param period 周期
     * @param limit 条数
     * @return K 线点
     */
    List<BroadMarketKlinePointVO> selectLatestWindow(@Param("table") String table,
                                                      @Param("goodId") Integer goodId,
                                                      @Param("period") String period,
                                                      @Param("limit") int limit);

    /**
     * 取严格早于 {@code beforeMs} 的最近 {@code limit} 根，结果按时间升序。
     * @param table 白名单表名
     * @param goodId 饰品 good_id
     * @param period 周期
     * @param beforeMs 游标，不包含
     * @param limit 条数
     * @return K 线点
     */
    List<BroadMarketKlinePointVO> selectBeforeWindow(@Param("table") String table,
                                                      @Param("goodId") Integer goodId,
                                                      @Param("period") String period,
                                                      @Param("beforeMs") long beforeMs,
                                                      @Param("limit") int limit);

    /**
     * 判断游标之前是否还有 K 线。
     * @param table 白名单表名
     * @param goodId 饰品 good_id
     * @param period 周期
     * @param beforeMs 游标，不包含
     * @return 有则 1，没有则 null
     */
    Integer existsBefore(@Param("table") String table,
                          @Param("goodId") Integer goodId,
                          @Param("period") String period,
                          @Param("beforeMs") long beforeMs);

    /**
     * 判断该饰品在指定周期是否已经有任意一根 K 线。
     * 用来区分首次关注要全量，还是移除后再次关注只做差量。
     * @param table 白名单表名
     * @param goodId 饰品 good_id
     * @param period 周期
     * @return 有则 1，没有则 null
     */
    Integer existsByGoodAndPeriod(@Param("table") String table,
                                   @Param("goodId") Integer goodId,
                                   @Param("period") String period);

    /**
     * 取最近若干根日 K 的收盘价，按时间升序，供走势折线使用。
     * @param table 白名单表名
     * @param goodId 饰品 good_id
     * @param limit 条数
     * @return 收盘价
     */
    List<BigDecimal> selectRecentDayCloses(@Param("table") String table,
                                            @Param("goodId") Integer goodId,
                                            @Param("limit") int limit);

    /**
     * 读取某饰品某周期在闭区间内的 K 线，按时间升序。
     * 供 4 小时、日 K、周 K 按已入库时 K 计算，不访问外部接口。
     * @param table 白名单表名
     * @param goodId 饰品 good_id
     * @param period 周期，计算时固定为 1hour
     * @param startMs 起始毫秒，包含
     * @param endMs 结束毫秒，包含
     * @return K 线点
     */
    List<BroadMarketKlinePointVO> selectRange(@Param("table") String table,
                                               @Param("goodId") Integer goodId,
                                               @Param("period") String period,
                                               @Param("startMs") long startMs,
                                               @Param("endMs") long endMs);

    /**
     * 按闭区间读取 K 线，并限制条数。开放接口用 {@code maxPoints + 1} 判断是否超限。
     * @param table 白名单表名
     * @param goodId 饰品 good_id
     * @param period 周期
     * @param startMs 起始毫秒，包含
     * @param endMs 结束毫秒，包含
     * @param limit 最大条数
     * @return 按时间升序的 K 线点
     */
    List<BroadMarketKlinePointVO> selectRangeLimited(@Param("table") String table,
                                                      @Param("goodId") Integer goodId,
                                                      @Param("period") String period,
                                                      @Param("startMs") long startMs,
                                                      @Param("endMs") long endMs,
                                                      @Param("limit") int limit);
}
