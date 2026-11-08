package com.csgo.trading.service.trade;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.dto.trade.ItemBatchPurchaseDTO;
import com.csgo.trading.dto.trade.ItemBatchSellDTO;
import com.csgo.trading.dto.trade.ItemBindDTO;
import com.csgo.trading.dto.trade.ItemPurchaseDTO;
import com.csgo.trading.dto.trade.ItemSellDTO;
import com.csgo.trading.dto.trade.TransactionUpdateDTO;
import com.csgo.trading.vo.trade.ItemVO;

import java.util.List;

/**
 * 用户饰品库存与交易核心业务服务接口。
 * 管理 CSGO 饰品实例的购入、卖出、批量操作、交易修正、目录绑定及库存查询，是记账系统的核心写路径。
 */
public interface ItemService {
    /**
     * 记录单件饰品购入：从市场目录选品创建库存实例并写入 BUY 交易流水。
     * 校验目录饰品启用状态与分类一致性，自动解析 legacyItemTypeId 以兼容历史统计维度。
     * @param dto 购入信息：goodId、二级分类、购入价、交易时间、计数器类型、磨损等级等
     * @throws RuntimeException 饰品不在目录中或已停用；所选分类与饰品目录不匹配
     */
    void purchaseItem(ItemPurchaseDTO dto);

    /**
     * 记录单件饰品卖出：写入 SELL 交易流水（含平台手续费与已实现盈亏）并将饰品标记为已售出。
     * 盈亏 = 卖出价 × (1 - 手续费率) - 购入价；成功后重建该用户盈亏日历 Redis 缓存。
     * @param dto 卖出信息：饰品实例 ID、卖出价、平台手续费率（百分比）、交易时间
     * @throws RuntimeException 饰品不存在或无权操作；饰品已售出
     */
    void sellItem(ItemSellDTO dto);

    /**
     * 批量购入多件饰品，在同一事务内顺序调用 purchaseItem。
     * 任一件失败则整批回滚，避免部分入账。
     * @param dto 批量购入包装，内含多条 ItemPurchaseDTO
     * @throws RuntimeException 任一件购入失败时携带饰品名称与原因
     */
    void batchPurchaseItems(ItemBatchPurchaseDTO dto);

    /**
     * 批量卖出多件饰品，在同一事务内顺序调用 sellItem，最后统一重建盈亏日历缓存。
     * @param dto 批量卖出包装，内含多条 ItemSellDTO
     * @throws RuntimeException 任一件卖出失败时携带饰品 ID 与原因
     */
    void batchSellItems(ItemBatchSellDTO dto);

    /**
     * 修正已录入的交易流水（购入价/卖出价、时间、手续费率等），卖出记录会重新计算盈亏。
     * @param dto 交易更新信息，含交易记录 ID 及待修正字段
     * @throws RuntimeException 交易记录不存在；无权操作此交易记录
     */
    void updateTransaction(TransactionUpdateDTO dto);

    /**
     * 查询当前用户全部未售出库存饰品列表。
     * @return 饰品库存视图列表，含购入价、分类、磨损等展示字段
     */
    List<ItemVO> getInventoryItems();

    /**
     * 分页查询当前用户未售出库存，支持按遗留类型与名称筛选。
     * @param current 当前页码，从 1 开始
     * @param size 每页条数
     * @param itemTypeId 遗留饰品类型 ID，为空则不过滤
     * @param itemName 饰品名称模糊匹配，为空则不过滤
     * @return 分页饰品库存视图
     */
    PageResult<ItemVO> getInventoryPage(Long current, Long size, Long itemTypeId, String itemName);

    /**
     * 将用户已录入的饰品实例绑定到市场目录条目，补全 goodId、marketHashName 与分类信息。
     * 用于历史手工录入饰品与 CSQAQ 目录对齐，便于后续市价刷新与浮盈计算。
     * @param dto 绑定信息：用户饰品实例 ID 与目标 goodId
     * @throws RuntimeException 饰品不存在或无权操作；目录中不存在该饰品或已停用
     */
    void bindMarketItem(ItemBindDTO dto);
}
