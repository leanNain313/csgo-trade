package com.csgo.trading.service.trade;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.vo.trade.TransactionVO;

import java.util.List;

/**
 * 饰品交易流水查询与维护服务接口。
 * 交易记录关联具体饰品实例（Item），记录 BUY（购入）与 SELL（卖出）及平台手续费、已实现盈亏等 CSGO 交易核心字段。
 */
public interface TransactionService {
    /**
     * 查询当前用户的饰品交易流水全量列表，支持多维度筛选。
     * 从 UserContext 获取当前用户 ID，仅返回该用户饰品下的交易记录。
     * @param itemTypeId 遗留饰品类型 ID，为空则不过滤
     * @param transactionType 交易类型：BUY（购入）或 SELL（卖出），为空则不过滤
     * @param itemName 饰品名称模糊匹配，为空则不过滤
     * @param startDate 交易时间起始日期（yyyy-MM-dd），为空则不限
     * @param endDate 交易时间结束日期（yyyy-MM-dd），为空则不限
     * @return 交易流水视图列表，含饰品名称、价格、盈亏等展示字段
     */
    List<TransactionVO> getTransactionList(Long itemTypeId, String transactionType,
                                          String itemName, String startDate, String endDate);

    /**
     * 分页查询当前用户的饰品交易流水。
     * 筛选条件与 getTransactionList 一致。
     * @param current 当前页码，从 1 开始
     * @param size 每页条数
     * @param itemTypeId 遗留饰品类型 ID，为空则不过滤
     * @param transactionType 交易类型 BUY/SELL，为空则不过滤
     * @param itemName 饰品名称模糊匹配，为空则不过滤
     * @param startDate 交易时间起始日期，为空则不限
     * @param endDate 交易时间结束日期，为空则不限
     * @return 分页结果，含交易流水视图与总条数
     */
    PageResult<TransactionVO> getTransactionPage(Long current, Long size, Long itemTypeId,
                                                 String transactionType, String itemName,
                                                 String startDate, String endDate);

    /**
     * 删除指定交易流水记录，用于纠错或撤销误录的购入/卖出。
     * 校验记录归属当前用户；若为 SELL 记录，同步将饰品 isSold 恢复为未售出状态。
     * @param id 交易记录主键 ID
     * @throws RuntimeException 交易记录不存在；无权操作此交易记录（饰品不属于当前用户）
     */
    void deleteTransaction(Long id);
}
