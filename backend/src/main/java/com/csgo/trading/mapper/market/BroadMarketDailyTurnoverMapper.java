package com.csgo.trading.mapper.market;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.market.BroadMarketDailyTurnover;
import com.csgo.trading.vo.market.BroadMarketTurnoverVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 每日成交额汇总数据访问层，映射表 {@code broad_market_daily_turnover}。
 * <p>
 * 供折线图区间查询、按源+日期定位单日行，以及同步时 upsert。
 * 典型由 {@link com.csgo.trading.service.market.impl.BroadMarketServiceImpl} 注入调用。
 * </p>
 */
@Mapper
public interface BroadMarketDailyTurnoverMapper extends BaseMapper<BroadMarketDailyTurnover> {

    /**
     * 按日期区间查询成交额视图列表。
     * @param startDate 起始日（含），可空
     * @param endDate   结束日（含），可空
     * @return 成交额 VO 列表
     */
    List<BroadMarketTurnoverVO> selectByDateRange(@Param("startDate") LocalDate startDate,
                                                  @Param("endDate") LocalDate endDate);

    /**
     * 按数据源与业务日查询单行汇总。
     * @param source   数据源
     * @param statDate 业务日
     * @return 实体或 null
     */
    BroadMarketDailyTurnover selectBySourceDate(@Param("source") String source,
                                                @Param("statDate") LocalDate statDate);

    /**
     * 按源+业务日 upsert 日汇总。
     * @param record 日汇总实体
     */
    void upsert(BroadMarketDailyTurnover record);
}
