package com.csgo.trading.mapper.market;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.market.BroadMarketStatSnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * SteamDT 统计快照数据访问层，映射表 {@code broad_market_stat_snapshot}。
 * <p>
 * 概览接口通过 {@link #selectLatest(String)} 取最近一条快照。
 * 典型由 {@link com.csgo.trading.service.market.impl.BroadMarketServiceImpl} 注入调用。
 * </p>
 */
@Mapper
public interface BroadMarketStatSnapshotMapper extends BaseMapper<BroadMarketStatSnapshot> {

    /**
     * 查询指定数据源最新一条快照（按观测时间、主键倒序）。
     * @param source 数据源标识
     * @return 最新快照或 null
     */
    @Select("SELECT * FROM broad_market_stat_snapshot WHERE source = #{source} ORDER BY observed_at DESC, id DESC LIMIT 1")
    BroadMarketStatSnapshot selectLatest(@Param("source") String source);
}
