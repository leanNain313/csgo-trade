package com.csgo.trading.service.payment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.csgo.trading.entity.payment.PayOrder;
import com.csgo.trading.entity.payment.RefundRecord;
import com.csgo.trading.entity.payment.RefundTask;
import com.csgo.trading.mapper.payment.PayOrderMapper;
import com.csgo.trading.mapper.payment.RefundRecordMapper;
import com.csgo.trading.mapper.payment.RefundTaskMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 退款落库事务边界。
 * <p>
 * 独立成 Bean 是为了让 {@link Transactional} 真正经过代理生效：渠道退款是远程调用，
 * 必须在事务之外执行，只有数据库状态变更才放进短事务，避免长事务占连接与锁。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayRefundSettlementService {

    private final RefundTaskMapper refundTaskMapper;
    private final RefundRecordMapper refundRecordMapper;
    private final PayOrderMapper payOrderMapper;
    private final PaySettlementService paySettlementService;

    /**
     * 领取任务：只有一次能把状态从待执行/失败改为执行中。
     * @param taskId 任务主键
     * @param attemptCount 领取前的尝试次数
     * @return 领取成功返回 true
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean claimTask(Long taskId, Integer attemptCount) {
        int updated = refundTaskMapper.update(null, new LambdaUpdateWrapper<RefundTask>()
                .eq(RefundTask::getId, taskId)
                .in(RefundTask::getStatus, List.of(RefundTask.STATUS_PENDING, RefundTask.STATUS_FAILED))
                .set(RefundTask::getStatus, RefundTask.STATUS_PROCESSING)
                .set(RefundTask::getAttemptCount, (attemptCount == null ? 0 : attemptCount) + 1)
                .set(RefundTask::getUpdateTime, LocalDateTime.now()));
        return updated > 0;
    }

    /**
     * 复用或新建退款流水。退款单号与任务号一致，重试时不会换号。
     * @param task 任务
     * @return 退款流水
     */
    @Transactional(rollbackFor = Exception.class)
    public RefundRecord ensureRecord(RefundTask task) {
        RefundRecord existing = refundRecordMapper.selectOne(new LambdaQueryWrapper<RefundRecord>()
                .eq(RefundRecord::getRefundNo, task.getTaskNo())
                .last("LIMIT 1"));
        if (existing != null) {
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        RefundRecord record = new RefundRecord();
        record.setRefundNo(task.getTaskNo());
        record.setOrderNo(task.getOrderNo());
        record.setAmount(task.getRefundAmount());
        record.setReason(task.getReason());
        record.setStatus(RefundRecord.STATUS_REQUESTED);
        record.setOperatorId(task.getOperatorId());
        record.setRequestedAt(now);
        record.setCreateTime(now);
        record.setUpdateTime(now);
        refundRecordMapper.insert(record);
        return record;
    }

    /**
     * 退款成功：置流水成功、调整订单状态并结束任务，同一事务内完成。
     * @param record 退款流水
     * @param payload 渠道返回报文
     * @param refundAmount 渠道确认的退款金额
     * @param taskId 任务主键，可空
     */
    @Transactional(rollbackFor = Exception.class)
    public void complete(RefundRecord record, String payload, BigDecimal refundAmount, Long taskId) {
        LocalDateTime now = LocalDateTime.now();
        int updated = refundRecordMapper.update(null, new LambdaUpdateWrapper<RefundRecord>()
                .eq(RefundRecord::getId, record.getId())
                .ne(RefundRecord::getStatus, RefundRecord.STATUS_SUCCESS)
                .set(RefundRecord::getStatus, RefundRecord.STATUS_SUCCESS)
                .set(RefundRecord::getAmount, refundAmount == null ? record.getAmount() : refundAmount)
                .set(RefundRecord::getResultPayload, payload)
                .set(RefundRecord::getCompletedAt, now)
                .set(RefundRecord::getUpdateTime, now));
        if (updated == 0) {
            return;
        }
        BigDecimal refunded = sumSuccess(record.getOrderNo());
        PayOrder order = paySettlementService.findByOrderNo(record.getOrderNo());
        if (order != null) {
            String status = refunded.compareTo(order.getAmount()) >= 0
                    ? PayOrder.STATUS_REFUNDED : PayOrder.STATUS_PART_REFUNDED;
            payOrderMapper.update(null, new LambdaUpdateWrapper<PayOrder>()
                    .eq(PayOrder::getId, order.getId())
                    .set(PayOrder::getStatus, status)
                    .set(PayOrder::getUpdateTime, now));
        }
        if (taskId != null) {
            refundTaskMapper.update(null, new LambdaUpdateWrapper<RefundTask>()
                    .eq(RefundTask::getId, taskId)
                    .set(RefundTask::getStatus, RefundTask.STATUS_DONE)
                    .set(RefundTask::getNextRetryAt, null)
                    .set(RefundTask::getLastError, null)
                    .set(RefundTask::getUpdateTime, now));
        }
        log.info("退款成功 orderNo={} refundNo={} amount={}", record.getOrderNo(), record.getRefundNo(), refundAmount);
    }

    /**
     * 退款明确失败：流水与任务一起置失败，可复用原单号重试。
     * @param record 退款流水
     * @param taskId 任务主键
     * @param error 失败原因
     * @param retryable 是否安排自动重试
     */
    @Transactional(rollbackFor = Exception.class)
    public void fail(RefundRecord record, Long taskId, String error, boolean retryable) {
        LocalDateTime now = LocalDateTime.now();
        refundRecordMapper.update(null, new LambdaUpdateWrapper<RefundRecord>()
                .eq(RefundRecord::getId, record.getId())
                .ne(RefundRecord::getStatus, RefundRecord.STATUS_SUCCESS)
                .set(RefundRecord::getStatus, RefundRecord.STATUS_FAILED)
                .set(RefundRecord::getResultPayload, error)
                .set(RefundRecord::getUpdateTime, now));
        if (taskId != null) {
            markTaskFailed(taskId, error, retryable, 0);
        }
    }

    /**
     * 结果未知：流水保持待确认，交给退款查询补偿。
     * @param record 退款流水
     * @param taskId 任务主键
     * @param error 异常说明
     * @param attemptCount 已尝试次数，用于计算重试间隔
     */
    @Transactional(rollbackFor = Exception.class)
    public void markUncertain(RefundRecord record, Long taskId, String error, int attemptCount) {
        refundRecordMapper.update(null, new LambdaUpdateWrapper<RefundRecord>()
                .eq(RefundRecord::getId, record.getId())
                .ne(RefundRecord::getStatus, RefundRecord.STATUS_SUCCESS)
                .set(RefundRecord::getStatus, RefundRecord.STATUS_REQUESTED)
                .set(RefundRecord::getResultPayload, error)
                .set(RefundRecord::getUpdateTime, LocalDateTime.now()));
        if (taskId != null) {
            markTaskFailed(taskId, error, true, attemptCount);
        }
    }

    /**
     * 任务失败，按尝试次数给出下次重试时间。
     * @param taskId 任务主键
     * @param error 失败原因
     * @param retryable 是否自动重试
     * @param attemptCount 已尝试次数
     */
    @Transactional(rollbackFor = Exception.class)
    public void markTaskFailed(Long taskId, String error, boolean retryable, int attemptCount) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextRetry = retryable ? now.plusMinutes(Math.min(5L * Math.max(attemptCount, 1), 60L)) : null;
        refundTaskMapper.update(null, new LambdaUpdateWrapper<RefundTask>()
                .eq(RefundTask::getId, taskId)
                .set(RefundTask::getStatus, RefundTask.STATUS_FAILED)
                .set(RefundTask::getLastError, error)
                .set(RefundTask::getNextRetryAt, nextRetry)
                .set(RefundTask::getUpdateTime, now));
    }

    /**
     * 订单已成功退款总额。
     * @param orderNo 商户订单号
     * @return 成功退款金额
     */
    public BigDecimal sumSuccess(String orderNo) {
        BigDecimal total = BigDecimal.ZERO;
        List<RefundRecord> records = refundRecordMapper.selectList(new LambdaQueryWrapper<RefundRecord>()
                .eq(RefundRecord::getOrderNo, orderNo)
                .eq(RefundRecord::getStatus, RefundRecord.STATUS_SUCCESS));
        for (RefundRecord record : records) {
            total = total.add(record.getAmount() == null ? BigDecimal.ZERO : record.getAmount());
        }
        return total;
    }
}
