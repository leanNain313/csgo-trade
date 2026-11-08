package com.csgo.trading.mapper.trade;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.entity.trade.TransactionRecord;
import com.csgo.trading.vo.trade.ChartDataVO;
import com.csgo.trading.vo.trade.PieDataVO;
import com.csgo.trading.vo.trade.RealizedPnlSplitVO;
import com.csgo.trading.vo.trade.TransactionVO;
import org.apache.ibatis.annotations.Param;
import java.math.BigDecimal;
import java.util.List;

/**
 * 交易流水数据访问层，映射数据库表 {@code transaction_record} 至实体 {@link TransactionRecord}。
 * <p>
 * 继承 MyBatis-Plus {@link BaseMapper} 提供基础 CRUD，并扩展多表联查与聚合统计方法，
 * 支撑交易历史查询、分页筛选及首页仪表盘图表数据组装。
 * 典型用法：由 {@link com.csgo.trading.service.trade.impl.TransactionServiceImpl} 注入调用。
 * </p>
 */
public interface TransactionMapper extends BaseMapper<TransactionRecord> {

    /**
     * 按条件查询用户的交易流水列表（不分页）。
     * @param userId          用户 ID
     * @param itemTypeId      饰品类型 ID 筛选，null 表示不限
     * @param transactionType 交易类型筛选（BUY/SELL），null 表示不限
     * @param itemName        饰品名称模糊匹配，null 表示不限
     * @param startDate       成交时间起始日期（含），格式 yyyy-MM-dd
     * @param endDate         成交时间截止日期（含），格式 yyyy-MM-dd
     * @return 联表查询后的交易视图列表
     */
    List<TransactionVO> getTransactionList(@Param("userId") Long userId,
                                          @Param("itemTypeId") Long itemTypeId,
                                          @Param("transactionType") String transactionType,
                                          @Param("itemName") String itemName,
                                          @Param("startDate") String startDate,
                                          @Param("endDate") String endDate);

    /**
     * 按条件分页查询用户的交易流水。
     * @param page            MyBatis-Plus 分页对象，方法执行后自动填充 total
     * @param userId          用户 ID
     * @param itemTypeId      饰品类型 ID 筛选，null 表示不限
     * @param transactionType 交易类型筛选（BUY/SELL），null 表示不限
     * @param itemName        饰品名称模糊匹配，null 表示不限
     * @param startDate       成交时间起始日期（含）
     * @param endDate         成交时间截止日期（含）
     * @return 当前页的交易视图列表
     */
    List<TransactionVO> getTransactionPage(Page<TransactionVO> page,
                                          @Param("userId") Long userId,
                                          @Param("itemTypeId") Long itemTypeId,
                                          @Param("transactionType") String transactionType,
                                          @Param("itemName") String itemName,
                                          @Param("startDate") String startDate,
                                          @Param("endDate") String endDate);

    /**
     * 按日期聚合用户的购入金额，用于购入趋势折线图。
     * @param userId    用户 ID
     * @param startDate 统计起始日期
     * @param endDate   统计截止日期
     * @return 按日期排序的图表数据点列表
     */
    List<ChartDataVO> getPurchaseChart(@Param("userId") Long userId,
                                       @Param("startDate") String startDate,
                                       @Param("endDate") String endDate);

    /**
     * 按日期聚合用户的卖出金额，用于卖出趋势折线图。
     * @param userId    用户 ID
     * @param startDate 统计起始日期
     * @param endDate   统计截止日期
     * @return 按日期排序的图表数据点列表
     */
    List<ChartDataVO> getSellChart(@Param("userId") Long userId,
                                   @Param("startDate") String startDate,
                                   @Param("endDate") String endDate);

    /**
     * 按日期聚合用户的已实现盈亏，用于盈亏趋势折线图。
     * @param userId    用户 ID
     * @param startDate 统计起始日期
     * @param endDate   统计截止日期
     * @return 按日期排序的图表数据点列表
     */
    List<ChartDataVO> getProfitChart(@Param("userId") Long userId,
                                     @Param("startDate") String startDate,
                                     @Param("endDate") String endDate);

    /**
     * 按饰品类型分组统计用户的已实现盈亏占比，用于饼图。
     * @param userId 用户 ID
     * @return 各类型名称与盈亏金额的列表
     */
    List<PieDataVO> getProfitByType(@Param("userId") Long userId);

    /**
     * 汇总用户在指定时间范围内的累计购入金额。
     * @param userId    用户 ID
     * @param startDate 统计起始日期，null 表示不限
     * @param endDate   统计截止日期，null 表示不限
     * @return 购入总额（元），无记录时返回 null 或 0
     */
    BigDecimal getTotalPurchase(@Param("userId") Long userId,
                                @Param("startDate") String startDate,
                                @Param("endDate") String endDate);

    /**
     * 汇总用户在指定时间范围内的累计卖出金额。
     * @param userId    用户 ID
     * @param startDate 统计起始日期，null 表示不限
     * @param endDate   统计截止日期，null 表示不限
     * @return 卖出总额（元）
     */
    BigDecimal getTotalSell(@Param("userId") Long userId,
                           @Param("startDate") String startDate,
                           @Param("endDate") String endDate);

    /**
     * 汇总用户在指定时间范围内的累计已实现盈亏。
     * @param userId    用户 ID
     * @param startDate 统计起始日期，null 表示不限
     * @param endDate   统计截止日期，null 表示不限
     * @return 已实现盈亏总额（元）
     */
    BigDecimal getTotalProfit(@Param("userId") Long userId,
                             @Param("startDate") String startDate,
                             @Param("endDate") String endDate);

    /**
     * 计算用户当前持有库存的购入成本总和，作为库存估值的基础。
     * @param userId 用户 ID
     * @return 库存购入成本总额（元）
     */
    BigDecimal getInventoryValue(@Param("userId") Long userId);

    /**
     * 查询所有存在已实现盈亏记录的用户 ID 列表。
     * <p>
     * 供定时任务批量处理盈亏相关逻辑时使用，避免全表扫描用户表。
     * </p>
     * @return 去重后的用户 ID 列表
     */
    List<Long> listProfitUserIds();

    /**
     * 把用户已卖出盈亏拆成亏损和盈利两个正数。
     * 亏损是负利润的绝对值合计，盈利是正利润合计，个人中心用它们代入本金公式。
     * @param userId 用户 ID
     * @return 一条拆分结果；没有卖出记录时两个金额都是 0
     */
    RealizedPnlSplitVO sumRealizedPnl(@Param("userId") Long userId);
}
