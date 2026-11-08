package com.csgo.trading.service.trade.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.entity.trade.InventoryUnrealizedDaily;
import com.csgo.trading.mapper.trade.InventoryUnrealizedDailyMapper;
import com.csgo.trading.mapper.trade.ItemMapper;
import com.csgo.trading.service.monitor.MonitorPriceService;
import com.csgo.trading.service.trade.InventoryUnrealizedDailyService;
import com.csgo.trading.service.trade.UnrealizedDailyCacheService;
import com.csgo.trading.vo.monitor.MonitorPriceQuote;
import com.csgo.trading.vo.trade.ItemVO;
import com.csgo.trading.vo.trade.UnrealizedCalendarVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/**
 * 库存未实现盈亏日采样与结算实现，定时任务驱动全站浮盈追踪。
 * 市价读取与饰品监控、库存列表共用的 10 分钟缓存；缺失或过期时由该缓存回源。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryUnrealizedDailyServiceImpl implements InventoryUnrealizedDailyService {

    private final ItemMapper itemMapper;
    private final InventoryUnrealizedDailyMapper dailyMapper;
    private final UnrealizedDailyCacheService unrealizedDailyCacheService;
    private final MonitorPriceService monitorPriceService;

    /**
     * 为所有有库存用户按共用市价缓存采样浮盈。缓存没有或超过 10 分钟时先回源再计算，当日无价跳过该件。
     */
    @Override
    public int sampleAll() {
        List<Long> userIds = itemMapper.listInventoryUserIds();
        if (userIds.isEmpty()) {
            log.info("无库存用户，跳过浮盈采样");
            return 0;
        }
        Map<Long, List<ItemVO>> userItems = new HashMap<>();
        Map<Integer, String> hashByGoodId = new LinkedHashMap<>();
        for (Long userId : userIds) {
            List<ItemVO> items = itemMapper.getInventoryItems(userId);
            userItems.put(userId, items);
            for (ItemVO item : items) {
                if (item.getGoodId() == null || StrUtil.isBlank(item.getMarketHashName())) {
                    continue;
                }
                hashByGoodId.putIfAbsent(item.getGoodId(), item.getMarketHashName());
            }
        }
        Map<Integer, MonitorPriceQuote> quotes = monitorPriceService.loadQuotes(hashByGoodId);
        LocalDate today = LocalDate.now();
        int count = 0;
        for (Long userId : userIds) {
            BigDecimal pnl = calculateUnrealizedPnl(userItems.get(userId), quotes);
            if (pnl == null) {
                continue;
            }
            recordSample(userId, today, pnl);
            count++;
        }
        log.info("浮盈采样完成，用户数: {}", count);
        return count;
    }

    /**
     * 将昨日未日结浮盈记录固化为 closingPnl，标记 settled=1，并重建受影响用户 Redis 浮盈日历。
     * @return 日结记录条数
     */
    @Override
    public int settleAll() {
        LocalDate yesterday = LocalDate.now().minusDays(1);
        List<InventoryUnrealizedDaily> records = dailyMapper.selectList(
                new LambdaQueryWrapper<InventoryUnrealizedDaily>()
                        .eq(InventoryUnrealizedDaily::getStatDate, yesterday)
                        .eq(InventoryUnrealizedDaily::getSettled, 0));
        Set<Long> affectedUsers = new HashSet<>();
        for (InventoryUnrealizedDaily record : records) {
            record.setSettled(1);
            record.setClosingPnl(record.getLastPnl());
            dailyMapper.updateById(record);
            affectedUsers.add(record.getUserId());
        }
        affectedUsers.forEach(unrealizedDailyCacheService::rebuildForUser);
        log.info("浮盈日结完成，日期: {}，记录数: {}", yesterday, records.size());
        return records.size();
    }

    /**
     * 委托 UnrealizedDailyCacheService 返回用户浮盈日历（带 Redis 缓存）。
     * @param userId 用户 ID
     * @param year 年份过滤
     * @return 浮盈日历列表
     */
    @Override
    public List<UnrealizedCalendarVO> getCalendar(Long userId, String year) {
        return unrealizedDailyCacheService.getCalendar(userId, year);
    }

    /**
     * 写入或更新当日浮盈采样：新记录初始化 max/min；已日结则跳过；否则更新 lastPnl 与采样次数。
     * 每次写入后 rebuildForUser 刷新 Redis。
     * @param userId 用户 ID
     * @param date 统计日期
     * @param pnl 当前汇总浮盈
     */
    private void recordSample(Long userId, LocalDate date, BigDecimal pnl) {
        InventoryUnrealizedDaily record = dailyMapper.selectOne(
                new LambdaQueryWrapper<InventoryUnrealizedDaily>()
                        .eq(InventoryUnrealizedDaily::getUserId, userId)
                        .eq(InventoryUnrealizedDaily::getStatDate, date));
        if (record == null) {
            record = new InventoryUnrealizedDaily();
            record.setUserId(userId);
            record.setStatDate(date);
            record.setClosingPnl(pnl);
            record.setMaxPnl(pnl);
            record.setMinPnl(pnl);
            record.setLastPnl(pnl);
            record.setSampleCount(1);
            record.setSettled(0);
            dailyMapper.insert(record);
        } else if (record.getSettled() != null && record.getSettled() == 1) {
            return;
        } else {
            record.setLastPnl(pnl);
            applyPnlExtrema(record, pnl);
            record.setSampleCount(record.getSampleCount() + 1);
            dailyMapper.updateById(record);
        }
        unrealizedDailyCacheService.rebuildForUser(userId);
    }

    /**
     * 按共用市价缓存与购入价逐件累加未售出饰品浮盈；缺价或缺购入价则跳过该件。
     * 一件都没有有效市价时返回 null，避免把「没取到价」记成 0，把当日最高钉死。
     * @param items 用户未售出库存列表
     * @param quotes 按 goodId 取到的有效市价
     * @return 汇总浮盈金额；无法计价时为 null
     */
    private BigDecimal calculateUnrealizedPnl(List<ItemVO> items, Map<Integer, MonitorPriceQuote> quotes) {
        if (items == null || items.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        int priced = 0;
        for (ItemVO item : items) {
            if (item.getGoodId() == null || item.getPurchasePrice() == null || quotes == null) {
                continue;
            }
            MonitorPriceQuote quote = quotes.get(item.getGoodId());
            if (quote == null || quote.getPrice() == null) {
                continue;
            }
            total = total.add(quote.getPrice().subtract(item.getPurchasePrice()));
            priced++;
        }
        if (priced == 0) {
            return null;
        }
        return total;
    }

    /**
     * 根据新采样值更新当日最高/最低浮盈。
     * 库表 max_pnl 默认 0，且缺价时曾把 0 当成采样值，负浮盈无法超过它，最高会一直停在 0。
     */
    private void applyPnlExtrema(InventoryUnrealizedDaily record, BigDecimal pnl) {
        BigDecimal maxPnl = resolveMaxPnl(record.getMaxPnl(), record.getMinPnl(), record.getLastPnl());
        BigDecimal minPnl = record.getMinPnl();
        if (maxPnl == null || minPnl == null) {
            record.setMaxPnl(pnl);
            record.setMinPnl(pnl);
            return;
        }
        record.setMaxPnl(maxPnl.max(pnl));
        record.setMinPnl(minPnl.min(pnl));
    }

    /**
     * 丢掉默认值 0 的假最高：当天最低或当前浮盈为负时，用这两个真实值里较大的那个作为最高。
     */
    static BigDecimal resolveMaxPnl(BigDecimal maxPnl, BigDecimal minPnl, BigDecimal value) {
        if (maxPnl != null && maxPnl.compareTo(BigDecimal.ZERO) != 0
                && (minPnl == null || maxPnl.compareTo(minPnl) >= 0)) {
            return maxPnl;
        }
        BigDecimal repaired = null;
        if (minPnl != null && minPnl.compareTo(BigDecimal.ZERO) != 0) {
            repaired = minPnl;
        }
        if (value != null && value.compareTo(BigDecimal.ZERO) != 0) {
            repaired = repaired == null ? value : repaired.max(value);
        }
        return repaired != null ? repaired : maxPnl;
    }
}
