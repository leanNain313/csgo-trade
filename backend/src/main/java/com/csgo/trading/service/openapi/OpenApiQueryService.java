package com.csgo.trading.service.openapi;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import com.csgo.trading.vo.openapi.OpenMarketItemVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 开放平台只读查询。
 * <p>
 * 把外部参数交给已有的大盘、饰品 K 线和目录服务，不在请求里触发爬取或第三方调用。
 * 单次 K 线根数上限来自 {@code open-api.max-points}。
 * </p>
 */
public interface OpenApiQueryService {
    /**
     * 查询 CSQAQ 大盘在日期闭区间内的 K 线。
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param period K 线类型
     * @return K 线点
     */
    List<BroadMarketKlinePointVO> broadKline(LocalDate startDate, LocalDate endDate, String period);

    /**
     * 查询单个饰品在日期闭区间内的 K 线。
     * @param goodId 饰品 good_id
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param period K 线类型
     * @return K 线点
     */
    List<BroadMarketKlinePointVO> itemKline(Integer goodId, LocalDate startDate, LocalDate endDate, String period);

    /**
     * 分页查询启用中的饰品目录，只返回公开字段。
     * @param current 页码
     * @param size 每页条数，最大 100
     * @param keyword 名称关键字，可空
     * @return 分页目录
     */
    PageResult<OpenMarketItemVO> marketItems(Long current, Long size, String keyword);
}
