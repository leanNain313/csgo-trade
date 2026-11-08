package com.csgo.trading.mapper.market;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.market.BroadMarketSyncLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 大盘同步日志数据访问层，映射表 {@code broad_market_sync_log}。
 * <p>
 * 提供最近成功/尝试记录查询、载荷哈希比对及过期原始 JSON 清理。
 * 典型由 {@link com.csgo.trading.service.market.impl.BroadMarketServiceImpl} 注入调用。
 * </p>
 */
@Mapper
public interface BroadMarketSyncLogMapper extends BaseMapper<BroadMarketSyncLog> {

    /**
     * 查询最近一次非空载荷哈希，用于跳过未变化响应。
     */
    @Select("SELECT payload_hash FROM broad_market_sync_log WHERE source = #{source} AND dataset = #{dataset} AND (period = #{period} OR (period IS NULL AND #{period} IS NULL)) AND payload_hash IS NOT NULL ORDER BY id DESC LIMIT 1")
    String selectLatestPayloadHash(@Param("source") String source,
                                   @Param("dataset") String dataset,
                                   @Param("period") String period);

    /**
     * 查询最近一次成功同步日志。
     */
    @Select("SELECT * FROM broad_market_sync_log WHERE source = #{source} AND dataset = #{dataset} AND (period = #{period} OR (period IS NULL AND #{period} IS NULL)) AND success = 1 ORDER BY id DESC LIMIT 1")
    BroadMarketSyncLog selectLatestSuccess(@Param("source") String source,
                                           @Param("dataset") String dataset,
                                           @Param("period") String period);

    /**
     * 查询最近一次尝试（成功或失败）。
     */
    @Select("SELECT * FROM broad_market_sync_log WHERE source = #{source} AND dataset = #{dataset} AND (period = #{period} OR (period IS NULL AND #{period} IS NULL)) ORDER BY id DESC LIMIT 1")
    BroadMarketSyncLog selectLatestAttempt(@Param("source") String source,
                                           @Param("dataset") String dataset,
                                           @Param("period") String period);

    /**
     * 清空早于 cutoff 的原始 payload_json，保留元数据与哈希。
     * @param cutoff 截止创建时间
     * @return 影响行数
     */
    @Update("UPDATE broad_market_sync_log SET payload_json = NULL WHERE payload_json IS NOT NULL AND create_time < #{cutoff}")
    int clearExpiredPayloads(@Param("cutoff") LocalDateTime cutoff);
}
