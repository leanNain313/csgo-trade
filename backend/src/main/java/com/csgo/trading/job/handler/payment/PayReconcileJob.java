package com.csgo.trading.job.handler.payment;

import com.csgo.trading.job.ScheduledJob;
import com.csgo.trading.service.payment.PayReconcileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 支付对账兜底任务。每轮核对未支付订单、超时订单与退款流水，发现差异写入异常表。
 * 代码就绪后在定时任务页登记一次才会按 Cron 执行。
 */
@Component
@RequiredArgsConstructor
public class PayReconcileJob implements ScheduledJob {
    private final PayReconcileService payReconcileService;

    @Override
    public String code() {
        return "payReconcile";
    }

    @Override
    public String name() {
        return "支付对账兜底";
    }

    @Override
    public String description() {
        return "查单补记支付、关闭超时订单、确认退款结果并执行待退款任务";
    }

    @Override
    public String defaultCron() {
        return "0 0/10 * * * ?";
    }

    @Override
    public String execute() {
        return payReconcileService.reconcile();
    }
}
