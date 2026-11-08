package com.csgo.trading.service.payment;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.domain.AlipayTradeFastpayRefundQueryModel;
import com.alipay.api.domain.AlipayTradeRefundModel;
import com.alipay.api.request.AlipayTradeFastpayRefundQueryRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.response.AlipayTradeFastpayRefundQueryResponse;
import com.alipay.api.response.AlipayTradeRefundResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.config.properties.PayProperties;
import com.csgo.trading.entity.payment.PayException;
import com.csgo.trading.entity.payment.PayOrder;
import com.csgo.trading.entity.payment.RefundRecord;
import com.csgo.trading.entity.payment.RefundTask;
import com.csgo.trading.mapper.payment.RefundRecordMapper;
import com.csgo.trading.mapper.payment.RefundTaskMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 退款服务：管理员发起待退款任务、异步执行、结果查询补偿。
 * <p>
 * 管理员只往 {@code refund_task} 写一条申请，渠道退款由任务执行器在事务外完成，数据库变更再交给
 * {@link PayRefundSettlementService} 的短事务处理。可退余额按「订单金额 - 已成功退款 - 在途退款 - 待处理任务」
 * 计算，并用订单级 Redis 锁串行化同一订单的退款操作，确保累计退款不超过实付金额。
 * 退款失败重试复用同一退款单号，符合支付宝对 {@code out_request_no} 的幂等要求。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayRefundService {

    private static final DateTimeFormatter TASK_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String REFUND_SUCCESS = "REFUND_SUCCESS";
    /** 同一订单退款串行化 */
    private static final String ORDER_LOCK_PREFIX = "refund:order:";
    private static final List<String> REFUNDABLE_ORDER_STATUSES =
            List.of(PayOrder.STATUS_PAID, PayOrder.STATUS_PART_REFUNDED);

    private final RefundTaskMapper refundTaskMapper;
    private final RefundRecordMapper refundRecordMapper;
    private final PayChannelConfigService payChannelConfigService;
    private final PayExceptionService payExceptionService;
    private final PaySettlementService paySettlementService;
    private final PayRefundSettlementService refundSettlementService;
    private final PayLockService payLockService;
    private final PayProperties payProperties;

    /**
     * 管理员申请退款，写入待退款任务。真正的退款由任务执行器完成。
     * @param orderNo 商户订单号
     * @param amount 退款金额，为空表示退可退余额
     * @param reason 退款原因
     * @param operatorId 操作管理员 ID
     * @return 新建的待退款任务
     */
    @Transactional(rollbackFor = Exception.class)
    public RefundTask apply(String orderNo, BigDecimal amount, String reason, Long operatorId) {
        PayOrder order = requireOrder(orderNo);
        if (!REFUNDABLE_ORDER_STATUSES.contains(order.getStatus())) {
            throw new RuntimeException("只有已支付订单可以发起退款");
        }
        BigDecimal available = availableForRefund(order);
        if (available.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("该订单已无可退余额");
        }
        BigDecimal refundAmount = amount == null ? available : amount.setScale(2, RoundingMode.HALF_UP);
        if (refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("退款金额必须大于 0");
        }
        if (refundAmount.compareTo(available) > 0) {
            throw new RuntimeException("退款金额超过可退余额 " + available);
        }
        LocalDateTime now = LocalDateTime.now();
        RefundTask task = new RefundTask();
        task.setTaskNo("RT" + now.format(TASK_TIME) + RandomUtil.randomNumbers(4));
        task.setOrderNo(orderNo);
        task.setRefundAmount(refundAmount);
        task.setReason(StrUtil.trimToNull(reason));
        task.setOperatorId(operatorId);
        task.setStatus(RefundTask.STATUS_PENDING);
        task.setAttemptCount(0);
        task.setCreateTime(now);
        task.setUpdateTime(now);
        refundTaskMapper.insert(task);
        return task;
    }

    /**
     * 执行一条待退款任务。远程调用在事务外，数据库变更走短事务；同一任务只有一次能领到执行权。
     * @param taskId 任务主键
     * @return 执行结果说明
     */
    public String executeTask(Long taskId) {
        RefundTask task = refundTaskMapper.selectById(taskId);
        if (task == null) {
            throw new RuntimeException("退款任务不存在");
        }
        String lockToken = payLockService.tryLock(ORDER_LOCK_PREFIX + task.getOrderNo(), Duration.ofMinutes(2));
        if (lockToken == null) {
            throw new RuntimeException("该订单正在处理其他退款，请稍后再试");
        }
        try {
            if (!refundSettlementService.claimTask(task.getId(), task.getAttemptCount())) {
                throw new RuntimeException("该退款任务正在处理或已完成");
            }
            int attempts = (task.getAttemptCount() == null ? 0 : task.getAttemptCount()) + 1;
            PayOrder order = requireOrder(task.getOrderNo());
            if (!REFUNDABLE_ORDER_STATUSES.contains(order.getStatus())) {
                refundSettlementService.markTaskFailed(task.getId(), "订单当前状态不可退款：" + order.getStatus(), false, attempts);
                return "FAILED:订单当前状态不可退款";
            }
            RefundRecord record = refundSettlementService.ensureRecord(task);
            BigDecimal available = availableForRefund(order);
            if (task.getRefundAmount().compareTo(available) > 0) {
                payExceptionService.record(order.getOrderNo(), null, record.getId(),
                        PayException.TYPE_REFUND_OVERFLOW, available, task.getRefundAmount(),
                        PayExceptionService.details("taskNo", task.getTaskNo()));
                refundSettlementService.fail(record, task.getId(), "退款金额超过可退余额", false);
                return "FAILED:退款金额超过可退余额";
            }
            return callChannelRefund(task, record, attempts);
        } finally {
            payLockService.unlock(ORDER_LOCK_PREFIX + task.getOrderNo(), lockToken);
        }
    }

    /**
     * 批量执行到期的待退款任务，供对账任务调用。
     * @param limit 单批上限
     * @return 成功退款笔数
     */
    public int executePendingTasks(int limit) {
        LocalDateTime now = LocalDateTime.now();
        List<RefundTask> tasks = refundTaskMapper.selectList(new LambdaQueryWrapper<RefundTask>()
                .in(RefundTask::getStatus, List.of(RefundTask.STATUS_PENDING, RefundTask.STATUS_FAILED))
                .and(w -> w.isNull(RefundTask::getNextRetryAt).or().le(RefundTask::getNextRetryAt, now))
                .orderByAsc(RefundTask::getId)
                .last("LIMIT " + Math.max(1, limit)));
        int success = 0;
        for (RefundTask task : tasks) {
            try {
                if (executeTask(task.getId()).startsWith("SUCCESS")) {
                    success++;
                }
            } catch (RuntimeException e) {
                log.warn("执行退款任务失败 taskId={}: {}", task.getId(), e.getMessage());
            }
        }
        return success;
    }

    /**
     * 查询退款结果未知的流水，向支付宝补偿确认。
     * @return 本次确认为退款成功的笔数
     */
    public int syncUncertainRefunds() {
        LocalDateTime deadline = LocalDateTime.now()
                .minusMinutes(Math.max(payProperties.getRefundQueryDelayMinutes(), 1));
        List<RefundRecord> records = refundRecordMapper.selectList(new LambdaQueryWrapper<RefundRecord>()
                .in(RefundRecord::getStatus, List.of(RefundRecord.STATUS_REQUESTED, RefundRecord.STATUS_PROCESSING))
                .le(RefundRecord::getUpdateTime, deadline)
                .orderByAsc(RefundRecord::getId)
                .last("LIMIT 100"));
        int success = 0;
        for (RefundRecord record : records) {
            RefundQueryState state = queryRefund(record);
            if (state == null) {
                continue;
            }
            if (state.success()) {
                refundSettlementService.complete(record, state.raw(), state.refundAmount(), null);
                success++;
            } else if (state.notExist()) {
                refundSettlementService.fail(record, null, "支付宝未查到该退款，可重新发起", false);
            }
        }
        return success;
    }

    /**
     * 后台待退款任务分页。
     * @param current 页码
     * @param size 每页条数
     * @param status 状态，可空
     * @param orderNo 订单号，可空
     * @return 分页结果
     */
    public PageResult<RefundTask> page(Long current, Long size, String status, String orderNo) {
        long pageNo = current == null || current < 1 ? 1 : current;
        long pageSize = size == null || size < 1 ? 10 : Math.min(size, 100);
        LambdaQueryWrapper<RefundTask> wrapper = new LambdaQueryWrapper<RefundTask>()
                .eq(StrUtil.isNotBlank(status), RefundTask::getStatus, status)
                .like(StrUtil.isNotBlank(orderNo), RefundTask::getOrderNo, orderNo)
                .orderByDesc(RefundTask::getId);
        Page<RefundTask> page = refundTaskMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, pageSize);
    }

    /**
     * 计算订单当前可退余额。
     * @param order 订单
     * @return 可退金额，不小于 0
     */
    public BigDecimal availableForRefund(PayOrder order) {
        BigDecimal amount = order.getAmount() == null ? BigDecimal.ZERO : order.getAmount();
        BigDecimal available = amount.subtract(reservedAmount(order.getOrderNo()));
        return available.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : available;
    }

    /**
     * 订单已占用退款额度：已成功、在途的退款流水，加上尚未开始执行的待退款任务。
     * @param orderNo 订单号
     * @return 占用金额
     */
    public BigDecimal reservedAmount(String orderNo) {
        BigDecimal total = BigDecimal.ZERO;
        List<RefundRecord> records = refundRecordMapper.selectList(new LambdaQueryWrapper<RefundRecord>()
                .eq(RefundRecord::getOrderNo, orderNo)
                .in(RefundRecord::getStatus, List.of(RefundRecord.STATUS_REQUESTED,
                        RefundRecord.STATUS_PROCESSING, RefundRecord.STATUS_SUCCESS)));
        for (RefundRecord record : records) {
            total = total.add(record.getAmount() == null ? BigDecimal.ZERO : record.getAmount());
        }
        List<RefundTask> pending = refundTaskMapper.selectList(new LambdaQueryWrapper<RefundTask>()
                .eq(RefundTask::getOrderNo, orderNo)
                .eq(RefundTask::getStatus, RefundTask.STATUS_PENDING));
        for (RefundTask task : pending) {
            total = total.add(task.getRefundAmount() == null ? BigDecimal.ZERO : task.getRefundAmount());
        }
        return total;
    }

    /**
     * 订单已成功退款金额。
     * @param orderNo 订单号
     * @return 成功退款金额
     */
    public BigDecimal refundedAmount(String orderNo) {
        return refundSettlementService.sumSuccess(orderNo);
    }

    /**
     * 订单下的退款流水。
     * @param orderNo 订单号
     * @return 退款流水列表
     */
    public List<RefundRecord> recordsOf(String orderNo) {
        return refundRecordMapper.selectList(new LambdaQueryWrapper<RefundRecord>()
                .eq(RefundRecord::getOrderNo, orderNo)
                .orderByAsc(RefundRecord::getId));
    }

    /**
     * 调用统一收单交易退款接口。渠道调用不占数据库事务，结果再落库。
     * @param task 任务
     * @param record 退款流水
     * @param attempts 当前尝试次数
     * @return 结果说明
     */
    private String callChannelRefund(RefundTask task, RefundRecord record, int attempts) {
        try {
            AlipayClient client = payChannelConfigService.requireClient();
            AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
            AlipayTradeRefundModel model = new AlipayTradeRefundModel();
            model.setOutTradeNo(task.getOrderNo());
            model.setRefundAmount(task.getRefundAmount().setScale(2, RoundingMode.HALF_UP).toPlainString());
            model.setOutRequestNo(record.getRefundNo());
            model.setRefundReason(StrUtil.blankToDefault(task.getReason(), "管理员退款"));
            request.setBizModel(model);
            AlipayTradeRefundResponse response = client.execute(request);
            if (response.isSuccess()) {
                refundSettlementService.complete(record, response.getBody(), task.getRefundAmount(), task.getId());
                return "SUCCESS:" + record.getRefundNo();
            }
            String error = StrUtil.blankToDefault(response.getSubMsg(), response.getMsg());
            refundSettlementService.fail(record, task.getId(), StrUtil.maxLength(error, 900), false);
            return "FAILED:" + error;
        } catch (AlipayApiException e) {
            if (StrUtil.isNotBlank(e.getErrCode())) {
                refundSettlementService.fail(record, task.getId(),
                        StrUtil.maxLength(StrUtil.blankToDefault(e.getErrMsg(), "渠道拒绝了退款请求"), 900), false);
                return "FAILED:" + e.getErrMsg();
            }
            String error = StrUtil.maxLength("渠道网络异常，稍后重新查询：" + e.getMessage(), 900);
            refundSettlementService.markUncertain(record, task.getId(), error, attempts);
            return "FAILED:" + error;
        } catch (RuntimeException e) {
            String error = StrUtil.maxLength("退款请求异常：" + e.getMessage(), 900);
            refundSettlementService.markUncertain(record, task.getId(), error, attempts);
            return "FAILED:" + error;
        }
    }

    /**
     * 调用统一收单交易退款查询接口。
     * @param record 退款流水
     * @return 查询结果，无法判定时返回 null
     */
    private RefundQueryState queryRefund(RefundRecord record) {
        try {
            AlipayClient client = payChannelConfigService.requireClient();
            AlipayTradeFastpayRefundQueryRequest request = new AlipayTradeFastpayRefundQueryRequest();
            AlipayTradeFastpayRefundQueryModel model = new AlipayTradeFastpayRefundQueryModel();
            model.setOutTradeNo(record.getOrderNo());
            model.setOutRequestNo(record.getRefundNo());
            request.setBizModel(model);
            AlipayTradeFastpayRefundQueryResponse response = client.execute(request);
            if (response.isSuccess()) {
                boolean success = REFUND_SUCCESS.equalsIgnoreCase(response.getRefundStatus());
                BigDecimal amount = null;
                if (StrUtil.isNotBlank(response.getRefundAmount())) {
                    amount = new BigDecimal(response.getRefundAmount());
                }
                return new RefundQueryState(success, false, amount, response.getBody());
            }
            if ("TRADE_NOT_EXIST".equals(response.getSubCode())
                    || "ACQ.TRADE_NOT_EXIST".equals(response.getSubCode())) {
                return new RefundQueryState(false, true, null, response.getBody());
            }
            return null;
        } catch (AlipayApiException e) {
            log.warn("查询退款失败 refundNo={}: {}", record.getRefundNo(), e.getMessage());
            return null;
        } catch (RuntimeException e) {
            log.warn("查询退款跳过 refundNo={}: {}", record.getRefundNo(), e.getMessage());
            return null;
        }
    }

    /**
     * 按订单号取订单，不存在时抛出业务异常。
     * @param orderNo 商户订单号
     * @return 订单
     */
    private PayOrder requireOrder(String orderNo) {
        PayOrder order = paySettlementService.findByOrderNo(orderNo);
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        return order;
    }

    /**
     * 退款查询结果。
     * @param success 是否退款成功
     * @param notExist 渠道确认不存在该退款
     * @param refundAmount 渠道退款金额
     * @param raw 原始报文
     */
    private record RefundQueryState(boolean success, boolean notExist, BigDecimal refundAmount, String raw) {
    }
}
