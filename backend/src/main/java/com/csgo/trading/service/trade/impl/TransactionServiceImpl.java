package com.csgo.trading.service.trade.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.entity.trade.Item;
import com.csgo.trading.entity.trade.TransactionRecord;
import com.csgo.trading.mapper.trade.ItemMapper;
import com.csgo.trading.mapper.trade.TransactionMapper;
import com.csgo.trading.service.trade.TransactionService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.trade.TransactionVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * 饰品交易流水服务实现，查询与删除 BUY/SELL 交易记录。
 * 删除 SELL 记录时同步恢复饰品未售出状态；查询范围限定 UserContext 当前用户。
 */
@Service
@RequiredArgsConstructor
public class TransactionServiceImpl implements TransactionService {

    private final TransactionMapper transactionMapper;
    private final ItemMapper itemMapper;

    /**
     * 查询当前用户饰品交易流水全量列表，支持类型、名称与日期筛选。
     * @param itemTypeId 遗留类型 ID
     * @param transactionType BUY 或 SELL
     * @param itemName 饰品名模糊匹配
     * @param startDate 交易起始日期
     * @param endDate 交易结束日期
     * @return 交易流水视图列表
     */
    @Override
    public List<TransactionVO> getTransactionList(Long itemTypeId, String transactionType,
                                                  String itemName, String startDate, String endDate) {
        Long userId = UserContext.getUserId();
        return transactionMapper.getTransactionList(userId, itemTypeId, transactionType, itemName, startDate, endDate);
    }

    /**
     * 分页查询当前用户饰品交易流水。
     * @param current 页码
     * @param size 每页条数
     * @param itemTypeId 遗留类型 ID
     * @param transactionType BUY 或 SELL
     * @param itemName 饰品名模糊匹配
     * @param startDate 交易起始日期
     * @param endDate 交易结束日期
     * @return 分页交易流水
     */
    @Override
    public PageResult<TransactionVO> getTransactionPage(Long current, Long size, Long itemTypeId,
                                                        String transactionType, String itemName,
                                                        String startDate, String endDate) {
        Long userId = UserContext.getUserId();
        Page<TransactionVO> page = new Page<>(current, size);
        List<TransactionVO> records = transactionMapper.getTransactionPage(page, userId, itemTypeId, transactionType, itemName, startDate, endDate);
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 删除交易记录；若为 SELL 则将关联饰品 isSold 置 0，在同一事务内完成。
     * @param id 交易记录主键
     * @throws RuntimeException 记录不存在；饰品不属于当前用户
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTransaction(Long id) {
        Long userId = UserContext.getUserId();

        TransactionRecord transaction = transactionMapper.selectById(id);
        if (transaction == null) {
            throw new RuntimeException("交易记录不存在");
        }

        Item item = itemMapper.selectById(transaction.getItemId());
        if (item == null || !item.getUserId().equals(userId)) {
            throw new RuntimeException("无权操作此交易记录");
        }

        if ("SELL".equals(transaction.getTransactionType())) {
            item.setIsSold(0);
            itemMapper.updateById(item);
        }

        transactionMapper.deleteById(id);
    }
}
