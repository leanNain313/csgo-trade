package com.csgo.trading.service.trade.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.dto.trade.ItemBatchPurchaseDTO;
import com.csgo.trading.dto.trade.ItemBatchSellDTO;
import com.csgo.trading.dto.trade.ItemBindDTO;
import com.csgo.trading.dto.trade.ItemPurchaseDTO;
import com.csgo.trading.dto.trade.ItemSellDTO;
import com.csgo.trading.dto.trade.TransactionUpdateDTO;
import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.entity.trade.Item;
import com.csgo.trading.entity.trade.TransactionRecord;
import com.csgo.trading.mapper.trade.ItemMapper;
import com.csgo.trading.mapper.trade.TransactionMapper;
import com.csgo.trading.service.item.ItemCategoryService;
import com.csgo.trading.service.item.MarketItemService;
import com.csgo.trading.service.trade.DailyProfitCacheService;
import com.csgo.trading.service.trade.ItemService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.trade.ItemVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 用户饰品库存与交易核心业务实现，处理购入、卖出、批量操作、交易修正与目录绑定。
 * 卖出成功后调用 DailyProfitCacheService.rebuildForUser 刷新 Redis 盈亏日历；购入校验 MarketItem 目录有效性。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ItemServiceImpl implements ItemService {

    private final ItemMapper itemMapper;
    private final TransactionMapper transactionMapper;
    private final MarketItemService marketItemService;
    private final ItemCategoryService itemCategoryService;
    private final DailyProfitCacheService dailyProfitCacheService;

    /**
     * 从目录选品创建库存实例并写入 BUY 流水。分类只用来收窄搜索，库存上的二级分类和旧类型从目录关联解析。
     * @param dto 购入 DTO
     * @throws RuntimeException 目录无效或已停用
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void purchaseItem(ItemPurchaseDTO dto) {
        Long userId = UserContext.getUserId();

        MarketItem marketItem = marketItemService.getByGoodId(dto.getGoodId());
        if (marketItem == null || marketItem.getStatus() == null || marketItem.getStatus() != 1) {
            throw new RuntimeException("饰品不在目录中或已停用，请从目录选择");
        }
        Long categoryL2Id = itemCategoryService.resolveLinkedLevel2Id(marketItem.getId());
        Long legacyTypeId = itemCategoryService.resolveLegacyItemTypeId(marketItem.getId(), dto.getItemTypeId());

        Item item = new Item();
        item.setItemName(marketItem.getName());
        item.setGoodId(marketItem.getGoodId());
        item.setMarketHashName(marketItem.getMarketHashName());
        item.setCategoryL2Id(categoryL2Id);
        item.setItemTypeId(legacyTypeId);
        item.setCounterType(dto.getCounterType());
        item.setWearLevel(dto.getWearLevel() != null ? dto.getWearLevel() : marketItem.getWearLevel());
        item.setIsSold(0);
        item.setUserId(userId);
        itemMapper.insert(item);

        TransactionRecord record = new TransactionRecord();
        record.setItemId(item.getId());
        record.setTransactionType("BUY");
        record.setPrice(dto.getPrice());
        record.setTransactionTime(dto.getTransactionTime());
        transactionMapper.insert(record);
    }

    /**
     * 事务内顺序购入，任一件失败整批回滚。
     * @param dto 批量购入 DTO
     * @throws RuntimeException 携带失败饰品名称与原因
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchPurchaseItems(ItemBatchPurchaseDTO dto) {
        log.info("开始批量购入饰品，数量: {}", dto.getItems().size());

        int successCount = 0;
        for (ItemPurchaseDTO item : dto.getItems()) {
            try {
                purchaseItem(item);
                successCount++;
            } catch (Exception e) {
                log.error("批量购入失败，饰品: {}, 错误: {}", item.getItemName(), e.getMessage());
                throw new RuntimeException("批量购入失败: " + item.getItemName() + " - " + e.getMessage());
            }
        }

        log.info("批量购入完成，成功: {}", successCount);
    }

    /**
     * 写入 SELL 流水（含手续费与已实现盈亏），标记饰品已售，重建盈亏日历 Redis 缓存。
     * @param dto 卖出 DTO
     * @throws RuntimeException 饰品不存在、无权或已售出
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sellItem(ItemSellDTO dto) {
        Long userId = UserContext.getUserId();

        ItemVO itemVO = itemMapper.getItemWithPurchaseInfo(dto.getItemId(), userId);
        if (itemVO == null) {
            throw new RuntimeException("饰品不存在或无权操作");
        }
        if (itemVO.getIsSold() == 1) {
            throw new RuntimeException("饰品已售出");
        }

        BigDecimal purchasePrice = itemVO.getPurchasePrice();
        BigDecimal sellPrice = dto.getPrice();
        BigDecimal feeRate = dto.getPlatformFeeRate().divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
        BigDecimal actualSellPrice = sellPrice.multiply(BigDecimal.ONE.subtract(feeRate));
        BigDecimal profit = actualSellPrice.subtract(purchasePrice);
        BigDecimal profitRate = profit.divide(purchasePrice, 4, RoundingMode.HALF_UP)
                                      .multiply(new BigDecimal("100"));

        TransactionRecord record = new TransactionRecord();
        record.setItemId(dto.getItemId());
        record.setTransactionType("SELL");
        record.setPrice(dto.getPrice());
        record.setTransactionTime(dto.getTransactionTime());
        record.setPlatformFeeRate(dto.getPlatformFeeRate());
        record.setProfit(profit);
        record.setProfitRate(profitRate);
        transactionMapper.insert(record);

        Item item = new Item();
        item.setId(dto.getItemId());
        item.setIsSold(1);
        itemMapper.updateById(item);
        dailyProfitCacheService.rebuildForUser(userId);
    }

    /**
     * 事务内顺序卖出，结束后统一 rebuildForUser 盈亏日历。
     * @param dto 批量卖出 DTO
     * @throws RuntimeException 携带失败饰品 ID 与原因
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSellItems(ItemBatchSellDTO dto) {
        log.info("开始批量卖出饰品，数量: {}", dto.getItems().size());

        int successCount = 0;
        for (ItemSellDTO item : dto.getItems()) {
            try {
                sellItem(item);
                successCount++;
            } catch (Exception e) {
                log.error("批量卖出失败，饰品ID: {}, 错误: {}", item.getItemId(), e.getMessage());
                throw new RuntimeException("批量卖出失败: 饰品ID " + item.getItemId() + " - " + e.getMessage());
            }
        }

        log.info("批量卖出完成，成功: {}", successCount);
        dailyProfitCacheService.rebuildForUser(UserContext.getUserId());
    }

    /**
     * 修正交易价格与时间；SELL 记录按新价格与手续费率重算 profit/profitRate。
     * @param dto 交易更新 DTO
     * @throws RuntimeException 记录不存在或无权
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTransaction(TransactionUpdateDTO dto) {
        Long userId = UserContext.getUserId();
        log.info("更新交易记录，ID: {}", dto.getId());

        TransactionRecord record = transactionMapper.selectById(dto.getId());
        if (record == null) {
            throw new RuntimeException("交易记录不存在");
        }

        ItemVO itemVO = itemMapper.getItemWithPurchaseInfo(record.getItemId(), userId);
        if (itemVO == null) {
            throw new RuntimeException("无权操作此交易记录");
        }

        record.setPrice(dto.getPrice());
        record.setTransactionTime(dto.getTransactionTime());

        if ("SELL".equals(record.getTransactionType())) {
            if (dto.getPlatformFeeRate() != null) {
                record.setPlatformFeeRate(dto.getPlatformFeeRate());
            }

            if (itemVO.getPurchasePrice() != null) {
                BigDecimal purchasePrice = itemVO.getPurchasePrice();
                BigDecimal sellPrice = dto.getPrice();
                BigDecimal feeRate = record.getPlatformFeeRate().divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
                BigDecimal actualSellPrice = sellPrice.multiply(BigDecimal.ONE.subtract(feeRate));
                BigDecimal profit = actualSellPrice.subtract(purchasePrice);
                BigDecimal profitRate = profit.divide(purchasePrice, 4, RoundingMode.HALF_UP)
                                              .multiply(new BigDecimal("100"));

                record.setProfit(profit);
                record.setProfitRate(profitRate);
            }
        }

        transactionMapper.updateById(record);
        log.info("交易记录更新成功");
    }

    /**
     * 查询当前用户全部未售出库存。
     * @return 库存 VO 列表
     */
    @Override
    public List<ItemVO> getInventoryItems() {
        Long userId = UserContext.getUserId();
        return itemMapper.getInventoryItems(userId);
    }

    /**
     * 分页查询未售出库存，支持遗留类型与名称筛选。
     * @param current 页码
     * @param size 每页条数
     * @param itemTypeId 遗留类型 ID
     * @param itemName 名称模糊匹配
     * @return 分页库存
     */
    @Override
    public PageResult<ItemVO> getInventoryPage(Long current, Long size, Long itemTypeId, String itemName) {
        Long userId = UserContext.getUserId();
        Page<ItemVO> page = new Page<>(current, size);
        List<ItemVO> records = itemMapper.getInventoryPage(page, userId, itemTypeId, itemName);
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 将用户饰品实例绑定到目录 goodId，同步名称、hashName、分类与磨损，解析 legacyItemTypeId。
     * @param dto 绑定 DTO
     * @throws RuntimeException 饰品无权或目录无效
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindMarketItem(ItemBindDTO dto) {
        Long userId = UserContext.getUserId();
        Item item = itemMapper.selectById(dto.getItemId());
        if (item == null || !userId.equals(item.getUserId())) {
            throw new RuntimeException("饰品不存在或无权操作");
        }
        MarketItem marketItem = marketItemService.getByGoodId(dto.getGoodId());
        if (marketItem == null || marketItem.getStatus() == null || marketItem.getStatus() != 1) {
            throw new RuntimeException("目录中不存在该饰品");
        }
        item.setGoodId(marketItem.getGoodId());
        item.setMarketHashName(marketItem.getMarketHashName());
        item.setItemName(marketItem.getName());
        item.setCategoryL2Id(itemCategoryService.resolveLinkedLevel2Id(marketItem.getId()));
        if (marketItem.getWearLevel() != null && !marketItem.getWearLevel().isBlank()) {
            item.setWearLevel(marketItem.getWearLevel());
        }
        Long legacyTypeId = itemCategoryService.resolveLegacyItemTypeId(marketItem.getId(), item.getItemTypeId());
        if (legacyTypeId != null) {
            item.setItemTypeId(legacyTypeId);
        }
        itemMapper.updateById(item);
    }

}
