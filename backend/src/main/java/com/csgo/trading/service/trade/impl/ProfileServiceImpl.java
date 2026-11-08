package com.csgo.trading.service.trade.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.dto.trade.PrincipalAdjustDTO;
import com.csgo.trading.entity.system.SysScheduledJob;
import com.csgo.trading.entity.trade.InventoryPriceSnapshot;
import com.csgo.trading.entity.trade.UserPrincipal;
import com.csgo.trading.entity.trade.UserPrincipalLog;
import com.csgo.trading.job.handler.trade.InventoryPriceChangeJob;
import com.csgo.trading.mapper.system.SysScheduledJobMapper;
import com.csgo.trading.mapper.trade.InventoryPriceSnapshotMapper;
import com.csgo.trading.mapper.trade.ItemMapper;
import com.csgo.trading.mapper.trade.TransactionMapper;
import com.csgo.trading.mapper.trade.UserPrincipalLogMapper;
import com.csgo.trading.mapper.trade.UserPrincipalMapper;
import com.csgo.trading.service.monitor.MonitorPriceService;
import com.csgo.trading.service.trade.ProfileService;
import com.csgo.trading.util.JobCronInterval;
import com.csgo.trading.util.ProfileCapitalCalculator;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.monitor.MonitorPriceQuote;
import com.csgo.trading.vo.trade.ItemVO;
import com.csgo.trading.vo.trade.PriceChangeVO;
import com.csgo.trading.vo.trade.PrincipalLogVO;
import com.csgo.trading.vo.trade.ProfileOverviewVO;
import com.csgo.trading.vo.trade.RealizedPnlSplitVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 个人中心实现。
 * <p>
 * 本金单独记账。剩余本金等于本金减去卖出净亏损和在库购入价，目前总金额再加实时库存市值。卖出净亏损是亏损单减去盈利单。
 * 涨跌采样只记录有市价的在库饰品，对比对象是该饰品的上一轮快照；周期跟着定时任务的 Cron。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {
    private static final int LOG_LIMIT = 10;
    private static final int SNAPSHOT_KEEP_DAYS = 14;
    private static final int PREVIOUS_LOOKBACK_DAYS = 3;
    private final UserPrincipalMapper principalMapper;
    private final UserPrincipalLogMapper principalLogMapper;
    private final InventoryPriceSnapshotMapper snapshotMapper;
    private final ItemMapper itemMapper;
    private final TransactionMapper transactionMapper;
    private final MonitorPriceService monitorPriceService;
    private final SysScheduledJobMapper scheduledJobMapper;

    /**
     * 组装当前用户的个人中心总览。
     * 先取本金和卖出净亏损，再汇总在库购入价与实时市值。没有市价的饰品按购入价计入市值。
     * @return 总览，涨跌列表只含最近一轮能对比的饰品
     */
    @Override
    public ProfileOverviewVO getOverview() {
        return buildOverview(requireUserId());
    }

    /**
     * 增减本金。账户不存在时先建 0 元账户，再用行锁更新，避免并发加减把余额写乱。
     * @param dto 方向、金额、备注
     * @return 调整后的总览
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProfileOverviewVO adjustPrincipal(PrincipalAdjustDTO dto) {
        Long userId = requireUserId();
        String changeType = dto.getChangeType();
        if (!"ADD".equals(changeType) && !"SUB".equals(changeType)) {
            throw new RuntimeException("变动类型只能是增加或减少");
        }
        BigDecimal amount = ProfileCapitalCalculator.money(dto.getAmount());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("变动金额必须大于 0");
        }
        UserPrincipal account = lockOrCreate(userId);
        BigDecimal current = ProfileCapitalCalculator.money(account.getPrincipal());
        BigDecimal next = "ADD".equals(changeType) ? current.add(amount) : current.subtract(amount);
        if (next.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("减少后本金不能为负");
        }
        next = ProfileCapitalCalculator.money(next);
        LocalDateTime now = LocalDateTime.now();
        account.setPrincipal(next);
        account.setUpdateTime(now);
        principalMapper.updateById(account);
        UserPrincipalLog row = new UserPrincipalLog();
        row.setUserId(userId);
        row.setChangeType(changeType);
        row.setAmount(amount);
        row.setPrincipalAfter(next);
        row.setRemark(StrUtil.trimToNull(dto.getRemark()));
        row.setCreateTime(now);
        principalLogMapper.insert(row);
        return buildOverview(userId);
    }

    /**
     * 按当前任务周期为全部有库存用户写一轮市价快照。
     * 市价与库存列表共用缓存。上一轮取该饰品最近一条更早的快照，不按固定 60 分钟硬切。
     * @return 采样摘要
     */
    @Override
    public String sampleInventoryPriceChanges() {
        int intervalMinutes = designedIntervalMinutes();
        List<Long> userIds = itemMapper.listInventoryUserIds();
        if (CollUtil.isEmpty(userIds)) {
            log.info("无库存用户，跳过饰品涨跌采样");
            return "无库存用户，跳过饰品涨跌采样";
        }
        Map<Long, List<ItemVO>> userItems = new HashMap<>();
        Map<Integer, String> hashByGoodId = new LinkedHashMap<>();
        for (Long userId : userIds) {
            List<ItemVO> items = distinctItems(itemMapper.getInventoryItems(userId));
            userItems.put(userId, items);
            for (ItemVO item : items) {
                if (item.getGoodId() == null || StrUtil.isBlank(item.getMarketHashName())) {
                    continue;
                }
                hashByGoodId.putIfAbsent(item.getGoodId(), item.getMarketHashName());
            }
        }
        Map<Integer, MonitorPriceQuote> quotes = monitorPriceService.loadQuotes(hashByGoodId);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        String batchNo = IdUtil.fastSimpleUUID();
        int users = 0;
        int rows = 0;
        int compared = 0;
        for (Long userId : userIds) {
            int[] counts = writeUserSnapshots(userId, userItems.get(userId), quotes, now, batchNo, intervalMinutes);
            if (counts[0] > 0) {
                users++;
            }
            rows += counts[0];
            compared += counts[1];
        }
        snapshotMapper.delete(new LambdaQueryWrapper<InventoryPriceSnapshot>()
                .lt(InventoryPriceSnapshot::getSnapshotTime, now.minusDays(SNAPSHOT_KEEP_DAYS)));
        String message = "库存饰品涨跌采样完成，周期 " + intervalMinutes + " 分钟，用户数: " + users
                + "，快照: " + rows + "，可对比: " + compared;
        log.info(message);
        return message;
    }

    /**
     * 计算并填充一个用户的总览。调用方已经确认 userId 属于当前登录用户或任务内部。
     * @param userId 用户 ID
     * @return 总览
     */
    private ProfileOverviewVO buildOverview(Long userId) {
        UserPrincipal account = principalMapper.selectOne(new LambdaQueryWrapper<UserPrincipal>()
                .eq(UserPrincipal::getUserId, userId));
        BigDecimal principal = account == null ? BigDecimal.ZERO : account.getPrincipal();
        RealizedPnlSplitVO realized = transactionMapper.sumRealizedPnl(userId);
        BigDecimal realizedLoss = realized == null ? BigDecimal.ZERO : realized.getRealizedLoss();
        BigDecimal realizedProfit = realized == null ? BigDecimal.ZERO : realized.getRealizedProfit();
        List<ItemVO> items = distinctItems(itemMapper.getInventoryItems(userId));
        Map<Integer, String> hashByGoodId = new LinkedHashMap<>();
        for (ItemVO item : items) {
            if (item.getGoodId() != null && StrUtil.isNotBlank(item.getMarketHashName())) {
                hashByGoodId.putIfAbsent(item.getGoodId(), item.getMarketHashName());
            }
        }
        Map<Integer, MonitorPriceQuote> quotes = monitorPriceService.loadQuotes(hashByGoodId);
        BigDecimal floatingLoss = BigDecimal.ZERO;
        BigDecimal floatingProfit = BigDecimal.ZERO;
        BigDecimal inventoryCost = BigDecimal.ZERO;
        BigDecimal inventoryMarketValue = BigDecimal.ZERO;
        int pricedCount = 0;
        for (ItemVO item : items) {
            BigDecimal purchasePrice = item.getPurchasePrice();
            if (purchasePrice != null) {
                inventoryCost = inventoryCost.add(purchasePrice);
            }
            MonitorPriceQuote quote = item.getGoodId() == null || quotes == null ? null : quotes.get(item.getGoodId());
            if (quote != null && quote.getPrice() != null) {
                inventoryMarketValue = inventoryMarketValue.add(quote.getPrice());
                pricedCount++;
                if (purchasePrice != null) {
                    BigDecimal diff = quote.getPrice().subtract(purchasePrice);
                    if (diff.signum() < 0) {
                        floatingLoss = floatingLoss.add(diff.abs());
                    } else if (diff.signum() > 0) {
                        floatingProfit = floatingProfit.add(diff);
                    }
                }
            } else if (purchasePrice != null) {
                inventoryMarketValue = inventoryMarketValue.add(purchasePrice);
            }
        }
        ProfileCapitalCalculator.Figures figures = ProfileCapitalCalculator.calculate(
                principal, realizedLoss, realizedProfit, inventoryCost, inventoryMarketValue);
        ProfileOverviewVO vo = new ProfileOverviewVO();
        vo.setPrincipal(figures.principal());
        vo.setRemainingPrincipal(figures.remainingPrincipal());
        vo.setTotalAmount(figures.totalAmount());
        vo.setLoss(figures.loss());
        vo.setProfit(ProfileCapitalCalculator.money(realizedProfit));
        vo.setRealizedLoss(ProfileCapitalCalculator.money(realizedLoss));
        vo.setRealizedProfit(ProfileCapitalCalculator.money(realizedProfit));
        vo.setFloatingLoss(ProfileCapitalCalculator.money(floatingLoss));
        vo.setFloatingProfit(ProfileCapitalCalculator.money(floatingProfit));
        vo.setInventoryCost(figures.inventoryCost());
        vo.setInventoryMarketValue(figures.inventoryMarketValue());
        vo.setInventoryCount(items.size());
        vo.setPricedCount(pricedCount);
        int intervalMinutes = designedIntervalMinutes();
        vo.setIntervalMinutes(intervalMinutes);
        vo.setCompareLabel(JobCronInterval.compareLabel(intervalMinutes));
        fillPriceChanges(vo, userId);
        vo.setPrincipalLogs(recentLogs(userId));
        return vo;
    }

    /**
     * 写入一个用户本轮有市价的饰品快照。
     * @return 长度为 2 的数组，依次是写入条数、能和上一轮对比的条数
     */
    private int[] writeUserSnapshots(Long userId, List<ItemVO> items, Map<Integer, MonitorPriceQuote> quotes,
                                     LocalDateTime now, String batchNo, int intervalMinutes) {
        if (CollUtil.isEmpty(items) || quotes == null || quotes.isEmpty()) {
            return new int[]{0, 0};
        }
        Map<Integer, String> nameByGood = new LinkedHashMap<>();
        for (ItemVO item : items) {
            if (item.getGoodId() == null) {
                continue;
            }
            nameByGood.putIfAbsent(item.getGoodId(), StrUtil.blankToDefault(item.getItemName(), "未命名饰品"));
        }
        Map<Integer, InventoryPriceSnapshot> previous = previousByGood(userId, now);
        int rows = 0;
        int compared = 0;
        for (Map.Entry<Integer, String> entry : nameByGood.entrySet()) {
            MonitorPriceQuote quote = quotes.get(entry.getKey());
            if (quote == null || quote.getPrice() == null) {
                continue;
            }
            InventoryPriceSnapshot prev = previous.get(entry.getKey());
            InventoryPriceSnapshot row = new InventoryPriceSnapshot();
            row.setBatchNo(batchNo);
            row.setUserId(userId);
            row.setGoodId(entry.getKey());
            row.setItemName(entry.getValue());
            row.setPrice(ProfileCapitalCalculator.money(quote.getPrice()));
            row.setSnapshotTime(now);
            row.setIntervalMinutes(intervalMinutes);
            row.setCreateTime(now);
            if (prev != null && prev.getPrice() != null) {
                BigDecimal change = row.getPrice().subtract(prev.getPrice());
                row.setPrevPrice(ProfileCapitalCalculator.money(prev.getPrice()));
                row.setChangeAmount(ProfileCapitalCalculator.money(change));
                row.setPrevSnapshotTime(prev.getSnapshotTime());
                row.setActualMinutes(minutesBetween(prev.getSnapshotTime(), now));
                if (prev.getPrice().compareTo(BigDecimal.ZERO) != 0) {
                    row.setChangeRate(change.multiply(BigDecimal.valueOf(100))
                            .divide(prev.getPrice(), 4, RoundingMode.HALF_UP));
                }
                compared++;
            }
            snapshotMapper.insert(row);
            rows++;
        }
        return new int[]{rows, compared};
    }

    /**
     * 取该用户近几天内、早于本轮的每个饰品最近一条快照。
     * @param userId 用户 ID
     * @param now 本轮采样时间
     * @return key 为 goodId
     */
    private Map<Integer, InventoryPriceSnapshot> previousByGood(Long userId, LocalDateTime now) {
        List<InventoryPriceSnapshot> history = snapshotMapper.selectList(new LambdaQueryWrapper<InventoryPriceSnapshot>()
                .eq(InventoryPriceSnapshot::getUserId, userId)
                .lt(InventoryPriceSnapshot::getSnapshotTime, now)
                .ge(InventoryPriceSnapshot::getSnapshotTime, now.minusDays(PREVIOUS_LOOKBACK_DAYS))
                .orderByDesc(InventoryPriceSnapshot::getId));
        Map<Integer, InventoryPriceSnapshot> previous = new HashMap<>();
        for (InventoryPriceSnapshot row : history) {
            if (row.getGoodId() != null) {
                previous.putIfAbsent(row.getGoodId(), row);
            }
        }
        return previous;
    }

    /**
     * 把最近一轮可对比的涨跌填进总览，按涨跌幅绝对值从大到小排。
     * @param vo 正在组装的总览
     * @param userId 用户 ID
     */
    private void fillPriceChanges(ProfileOverviewVO vo, Long userId) {
        InventoryPriceSnapshot latest = snapshotMapper.selectOne(new LambdaQueryWrapper<InventoryPriceSnapshot>()
                .eq(InventoryPriceSnapshot::getUserId, userId)
                .orderByDesc(InventoryPriceSnapshot::getId)
                .last("LIMIT 1"));
        if (latest == null) {
            return;
        }
        vo.setSnapshotTime(latest.getSnapshotTime());
        List<InventoryPriceSnapshot> batch = snapshotMapper.selectList(new LambdaQueryWrapper<InventoryPriceSnapshot>()
                .eq(InventoryPriceSnapshot::getUserId, userId)
                .eq(InventoryPriceSnapshot::getBatchNo, latest.getBatchNo())
                .isNotNull(InventoryPriceSnapshot::getPrevPrice));
        List<PriceChangeVO> changes = new ArrayList<>();
        for (InventoryPriceSnapshot row : batch) {
            PriceChangeVO item = new PriceChangeVO();
            item.setGoodId(row.getGoodId());
            item.setItemName(row.getItemName());
            item.setPrice(row.getPrice());
            item.setPrevPrice(row.getPrevPrice());
            item.setChangeAmount(row.getChangeAmount());
            item.setChangeRate(row.getChangeRate());
            item.setSnapshotTime(row.getSnapshotTime());
            item.setPrevSnapshotTime(row.getPrevSnapshotTime());
            item.setActualMinutes(row.getActualMinutes());
            int designed = row.getIntervalMinutes() == null ? vo.getIntervalMinutes() : row.getIntervalMinutes();
            item.setCompareText(JobCronInterval.lineLabel(designed, row.getActualMinutes()));
            changes.add(item);
        }
        changes.sort(Comparator.comparing((PriceChangeVO item) -> item.getChangeRate() == null
                ? BigDecimal.ZERO : item.getChangeRate().abs()).reversed());
        vo.setPriceChanges(changes);
    }

    /**
     * 读取最近 10 条本金流水。
     * @param userId 用户 ID
     * @return 时间倒序的流水
     */
    private List<PrincipalLogVO> recentLogs(Long userId) {
        List<UserPrincipalLog> logs = principalLogMapper.selectList(new LambdaQueryWrapper<UserPrincipalLog>()
                .eq(UserPrincipalLog::getUserId, userId)
                .orderByDesc(UserPrincipalLog::getId)
                .last("LIMIT " + LOG_LIMIT));
        List<PrincipalLogVO> result = new ArrayList<>();
        for (UserPrincipalLog logRow : logs) {
            PrincipalLogVO item = new PrincipalLogVO();
            item.setId(logRow.getId());
            item.setChangeType(logRow.getChangeType());
            item.setAmount(logRow.getAmount());
            item.setPrincipalAfter(logRow.getPrincipalAfter());
            item.setRemark(logRow.getRemark());
            item.setCreateTime(logRow.getCreateTime());
            result.add(item);
        }
        return result;
    }

    /**
     * 锁定当前用户的本金账户；没有则插入 0 元后再锁。
     * 必须在调整本金的事务里调用，否则 FOR UPDATE 不会挡住并发修改。
     * @param userId 用户 ID
     * @return 已锁定的账户
     */
    private UserPrincipal lockOrCreate(Long userId) {
        UserPrincipal account = selectForUpdate(userId);
        if (account != null) {
            return account;
        }
        LocalDateTime now = LocalDateTime.now();
        account = new UserPrincipal();
        account.setUserId(userId);
        account.setPrincipal(ProfileCapitalCalculator.money(BigDecimal.ZERO));
        account.setCreateTime(now);
        account.setUpdateTime(now);
        try {
            principalMapper.insert(account);
        } catch (DuplicateKeyException ex) {
            log.info("本金账户已存在，改为锁定已有记录 userId={}", userId);
        }
        account = selectForUpdate(userId);
        if (account == null) {
            throw new RuntimeException("本金账户创建失败，请重试");
        }
        return account;
    }

    /**
     * 按用户锁定本金账户。
     * @param userId 用户 ID
     * @return 账户，不存在时为空
     */
    private UserPrincipal selectForUpdate(Long userId) {
        return principalMapper.selectOne(new LambdaQueryWrapper<UserPrincipal>()
                .eq(UserPrincipal::getUserId, userId)
                .last("FOR UPDATE"));
    }

    /**
     * 读取涨跌任务当前 Cron 对应的分钟数。任务表没有启用中的该逻辑时按 60 分钟。
     * @return 周期分钟数
     */
    private int designedIntervalMinutes() {
        try {
            SysScheduledJob job = scheduledJobMapper.selectOne(new LambdaQueryWrapper<SysScheduledJob>()
                    .eq(SysScheduledJob::getHandler, InventoryPriceChangeJob.CODE)
                    .eq(SysScheduledJob::getEnabled, 1)
                    .orderByAsc(SysScheduledJob::getId)
                    .last("LIMIT 1"));
            return JobCronInterval.minutes(job == null ? null : job.getCron());
        } catch (Exception ex) {
            log.warn("读取饰品涨跌采样周期失败，改用 60 分钟: {}", ex.getMessage());
            return 60;
        }
    }

    /**
     * 两个采样时间相差的分钟，不足 1 分钟但确实有间隔时记 1。
     * @param previous 上一轮时间
     * @param current 本轮时间
     * @return 分钟数
     */
    private int minutesBetween(LocalDateTime previous, LocalDateTime current) {
        if (previous == null || current == null) {
            return 0;
        }
        long minutes = Duration.between(previous, current).toMinutes();
        if (minutes < 1 && current.isAfter(previous)) {
            return 1;
        }
        return (int) Math.max(minutes, 0);
    }

    /**
     * 库存查询按购入流水联表，同一件饰品若有多条购入记录会重复出现。金额按件计算，这里先按饰品 ID 去重。
     * @param items 库存查询结果
     * @return 每件饰品只保留一条
     */
    private List<ItemVO> distinctItems(List<ItemVO> items) {
        if (CollUtil.isEmpty(items)) {
            return List.of();
        }
        Map<Long, ItemVO> unique = new LinkedHashMap<>();
        for (ItemVO item : items) {
            if (item.getId() != null) {
                unique.putIfAbsent(item.getId(), item);
            }
        }
        return new ArrayList<>(unique.values());
    }

    /**
     * 取当前登录用户，没有登录态时直接拒绝。
     * @return 用户 ID
     */
    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new RuntimeException("请先登录");
        }
        return userId;
    }
}
