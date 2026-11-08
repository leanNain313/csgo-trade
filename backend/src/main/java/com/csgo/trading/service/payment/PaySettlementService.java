package com.csgo.trading.service.payment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.csgo.trading.entity.member.MemberSubscription;
import com.csgo.trading.entity.payment.PayException;
import com.csgo.trading.entity.payment.PayOrder;
import com.csgo.trading.entity.payment.PayRecord;
import com.csgo.trading.mapper.payment.PayOrderMapper;
import com.csgo.trading.mapper.payment.PayRecordMapper;
import com.csgo.trading.service.member.MemberService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 支付落账事务边界。
 * <p>
 * 条件更新 {@code CREATED/PAYING -> PAID} 是唯一的幂等闸门：只有把状态改成功的那一次调用才发放会员权益，
 * 因此异步通知重放、主动查单与对账任务同时命中同一笔订单也不会重复开通。
 * 落账、写流水与发放权益在同一个事务内完成，任一环节失败整体回滚。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaySettlementService {

    /** 一个月按 30 天折算会员时长 */
    private static final int DAYS_PER_MONTH = 30;

    private final PayOrderMapper payOrderMapper;
    private final PayRecordMapper payRecordMapper;
    private final PayExceptionService payExceptionService;
    private final MemberService memberService;

    /**
     * 确认收款并把订单置为已支付。
     * <p>
     * 金额必须与订单金额严格相等，不一致只登记异常、不发放权益也不改单。
     * 订单已关闭却收到成功通知时同样只登记异常，等待管理员处理。
     * </p>
     * @param order 本地订单
     * @param providerTradeNo 渠道交易号
     * @param paidAmount 渠道确认金额
     * @param payload 已验签的通知或查询报文
     * @return 本次是否真正完成了落账
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean settlePaid(PayOrder order, String providerTradeNo, BigDecimal paidAmount, String payload) {
        if (paidAmount == null) {
            payExceptionService.record(order.getOrderNo(), null, null, PayException.TYPE_AMOUNT_MISMATCH,
                    order.getAmount(), null, PayExceptionService.details("reason", "渠道未返回金额"));
            return false;
        }
        if (paidAmount.compareTo(order.getAmount()) != 0) {
            payExceptionService.record(order.getOrderNo(), null, null, PayException.TYPE_AMOUNT_MISMATCH,
                    order.getAmount(), paidAmount,
                    PayExceptionService.details("reason", "实付金额与订单金额不一致", "planLevel", order.getPlanLevel()));
            return false;
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = payOrderMapper.update(null, new LambdaUpdateWrapper<PayOrder>()
                .eq(PayOrder::getOrderNo, order.getOrderNo())
                .in(PayOrder::getStatus, List.of(PayOrder.STATUS_CREATED, PayOrder.STATUS_PAYING))
                .set(PayOrder::getStatus, PayOrder.STATUS_PAID)
                .set(PayOrder::getPaidTime, now)
                .set(PayOrder::getUpdateTime, now));
        if (updated == 0) {
            PayOrder latest = findByOrderNo(order.getOrderNo());
            if (latest != null && PayOrder.STATUS_CLOSED.equals(latest.getStatus())) {
                payExceptionService.record(order.getOrderNo(), null, null, PayException.TYPE_PAID_AFTER_CLOSED,
                        order.getAmount(), paidAmount,
                        PayExceptionService.details("reason", "订单已关闭但渠道确认收款", "providerTradeNo", providerTradeNo));
            }
            return false;
        }
        upsertSuccessRecord(order, providerTradeNo, paidAmount, payload);
        memberService.apply(order.getUserId(), order.getPlanLevel(),
                order.getDurationMonths() == null ? DAYS_PER_MONTH : order.getDurationMonths() * DAYS_PER_MONTH,
                null, MemberSubscription.SOURCE_PAY, null, null, "支付订单 " + order.getOrderNo());
        log.info("支付订单已落账 orderNo={} userId={} amount={}", order.getOrderNo(), order.getUserId(), paidAmount);
        return true;
    }

    /**
     * 把订单关闭。只有仍未支付的订单能被关闭。
     * @param orderNo 商户订单号
     * @return 本次是否关闭成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean markClosed(String orderNo) {
        LocalDateTime now = LocalDateTime.now();
        int updated = payOrderMapper.update(null, new LambdaUpdateWrapper<PayOrder>()
                .eq(PayOrder::getOrderNo, orderNo)
                .in(PayOrder::getStatus, List.of(PayOrder.STATUS_CREATED, PayOrder.STATUS_PAYING))
                .set(PayOrder::getStatus, PayOrder.STATUS_CLOSED)
                .set(PayOrder::getUpdateTime, now));
        if (updated > 0) {
            payRecordMapper.update(null, new LambdaUpdateWrapper<PayRecord>()
                    .eq(PayRecord::getOutTradeNo, orderNo)
                    .eq(PayRecord::getStatus, PayRecord.STATUS_WAIT_BUYER_PAY)
                    .set(PayRecord::getStatus, PayRecord.STATUS_CLOSED)
                    .set(PayRecord::getUpdateTime, now));
        }
        return updated > 0;
    }

    /**
     * 把支付流水标记为异常，便于在后台按流水排查金额或状态冲突。
     * @param orderNo 商户订单号
     * @param payload 渠道返回的报文
     */
    @Transactional(rollbackFor = Exception.class)
    public void markRecordAbnormal(String orderNo, String payload) {
        payRecordMapper.update(null, new LambdaUpdateWrapper<PayRecord>()
                .eq(PayRecord::getOutTradeNo, orderNo)
                .set(PayRecord::getStatus, PayRecord.STATUS_ABNORMAL)
                .set(PayRecord::getNotifyPayload, payload)
                .set(PayRecord::getUpdateTime, LocalDateTime.now()));
    }

    /**
     * 按订单号取最新订单。
     * @param orderNo 商户订单号
     * @return 订单，不存在时为 null
     */
    public PayOrder findByOrderNo(String orderNo) {
        return payOrderMapper.selectOne(new LambdaQueryWrapper<PayOrder>()
                .eq(PayOrder::getOrderNo, orderNo)
                .last("LIMIT 1"));
    }

    /**
     * 写入或更新支付流水。首次通知时流水是刚创建的等待付款记录，这里直接覆盖为成功。
     * @param order 订单
     * @param providerTradeNo 渠道交易号
     * @param paidAmount 实收金额
     * @param payload 已验签报文
     */
    private void upsertSuccessRecord(PayOrder order, String providerTradeNo, BigDecimal paidAmount, String payload) {
        PayRecord existing = payRecordMapper.selectOne(new LambdaQueryWrapper<PayRecord>()
                .eq(PayRecord::getOutTradeNo, order.getOrderNo())
                .last("LIMIT 1"));
        LocalDateTime now = LocalDateTime.now();
        if (existing == null) {
            PayRecord record = new PayRecord();
            record.setOrderNo(order.getOrderNo());
            record.setChannel("ALIPAY");
            record.setOutTradeNo(order.getOrderNo());
            record.setProviderTradeNo(providerTradeNo);
            record.setAmount(paidAmount);
            record.setStatus(PayRecord.STATUS_SUCCESS);
            record.setNotifyPayload(payload);
            record.setPaidAt(now);
            record.setCreateTime(now);
            record.setUpdateTime(now);
            payRecordMapper.insert(record);
            return;
        }
        PayRecord patch = new PayRecord();
        patch.setId(existing.getId());
        patch.setProviderTradeNo(providerTradeNo);
        patch.setAmount(paidAmount);
        patch.setStatus(PayRecord.STATUS_SUCCESS);
        patch.setNotifyPayload(payload);
        patch.setPaidAt(now);
        patch.setUpdateTime(now);
        payRecordMapper.updateById(patch);
    }
}
