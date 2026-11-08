package com.csgo.trading.service.payment;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 支付对账兜底。
 * <p>
 * 定时把「本地订单 / 支付流水 / 退款流水」与支付宝侧核对：未支付订单逐笔查单补记，
 * 超时订单通知渠道关闭，退款结果未知的走退款查询确认，待退款任务按重试计划执行。
 * 发现差异统一写入异常表，不静默改账。整轮对账由 Redis 锁串行化，避免多实例重叠执行。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayReconcileService {

    private static final String RECONCILE_LOCK = "reconcile";

    private final PaymentOrderService paymentOrderService;
    private final PayRefundService payRefundService;
    private final PayChannelConfigService payChannelConfigService;
    private final PayLockService payLockService;

    /**
     * 执行一轮对账。
     * @return 本轮结果摘要
     */
    public String reconcile() {
        String token = payLockService.tryLock(RECONCILE_LOCK, Duration.ofMinutes(20));
        if (token == null) {
            return "上一轮对账仍在执行，本次跳过";
        }
        try {
            if (!payChannelConfigService.ready()) {
                return "支付渠道未就绪，对账跳过";
            }
            int settled = paymentOrderService.syncPendingPayments();
            int closed = paymentOrderService.closeExpiredOrders();
            int refundConfirmed = payRefundService.syncUncertainRefunds();
            int refunded = payRefundService.executePendingTasks(20);
            String summary = String.format("对账完成：补记支付 %d 笔，关闭超时订单 %d 笔，确认退款 %d 笔，执行退款任务 %d 笔",
                    settled, closed, refundConfirmed, refunded);
            log.info(summary);
            return summary;
        } finally {
            payLockService.unlock(RECONCILE_LOCK, token);
        }
    }
}
