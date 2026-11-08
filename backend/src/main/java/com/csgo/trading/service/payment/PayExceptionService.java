package com.csgo.trading.service.payment;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.entity.payment.PayException;
import com.csgo.trading.mapper.payment.PayExceptionMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 支付异常记录与处理。
 * <p>
 * 异常写入使用独立事务，外层业务回滚也不会丢掉异常留痕。发现差异只登记，
 * 不自动改单也不自动履约，交由管理员在订单管理界面确认处理。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayExceptionService {

    private static final DateTimeFormatter NUMBER_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final PayExceptionMapper payExceptionMapper;
    private final ObjectMapper objectMapper;

    /**
     * 登记一条支付异常。
     * @param orderNo 商户订单号，可空
     * @param payRecordId 支付流水主键，可空
     * @param refundRecordId 退款流水主键，可空
     * @param exceptionType 异常类型，取值见 {@link PayException}
     * @param expectedAmount 预期金额，可空
     * @param actualAmount 渠道实际金额，可空
     * @param details 差异详情，可空
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void record(String orderNo, Long payRecordId, Long refundRecordId, String exceptionType,
                       BigDecimal expectedAmount, BigDecimal actualAmount, Map<String, Object> details) {
        try {
            PayException entity = new PayException();
            entity.setExceptionNo("EX" + LocalDateTime.now().format(NUMBER_TIME) + RandomUtil.randomNumbers(6));
            entity.setOrderNo(orderNo);
            entity.setPayRecordId(payRecordId);
            entity.setRefundRecordId(refundRecordId);
            entity.setExceptionType(exceptionType);
            entity.setExpectedAmount(expectedAmount);
            entity.setActualAmount(actualAmount);
            entity.setDetails(details == null ? null : objectMapper.writeValueAsString(details));
            entity.setStatus(PayException.STATUS_OPEN);
            entity.setCreateTime(LocalDateTime.now());
            entity.setUpdateTime(LocalDateTime.now());
            payExceptionMapper.insert(entity);
            log.warn("支付异常已登记 type={} orderNo={} expected={} actual={} details={}",
                    exceptionType, orderNo, expectedAmount, actualAmount, entity.getDetails());
        } catch (Exception e) {
            log.error("支付异常登记失败 type={} orderNo={}: {}", exceptionType, orderNo, e.getMessage(), e);
        }
    }

    /**
     * 分页查询异常单。
     * @param current 页码，从 1 开始
     * @param size 每页条数
     * @param status 处理状态，可空
     * @param orderNo 订单号，可空
     * @return 分页结果
     */
    public PageResult<PayException> page(Long current, Long size, String status, String orderNo) {
        long pageNo = current == null || current < 1 ? 1 : current;
        long pageSize = size == null || size < 1 ? 10 : Math.min(size, 200);
        LambdaQueryWrapper<PayException> wrapper = new LambdaQueryWrapper<PayException>()
                .eq(status != null && !status.isBlank(), PayException::getStatus, status)
                .like(orderNo != null && !orderNo.isBlank(), PayException::getOrderNo, orderNo)
                .orderByDesc(PayException::getId);
        Page<PayException> page = payExceptionMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), pageNo, pageSize);
    }

    /**
     * 按处理状态更新异常单，写入处理人与结论。
     * @param id 异常单主键
     * @param status 目标状态
     * @param resolution 处理结论
     * @param operatorId 处理管理员 ID
     */
    public void resolve(Long id, String status, String resolution, Long operatorId) {
        if (!List.of(PayException.STATUS_PROCESSING, PayException.STATUS_RESOLVED, PayException.STATUS_IGNORED)
                .contains(status)) {
            throw new RuntimeException("不支持的处理状态");
        }
        PayException entity = payExceptionMapper.selectById(id);
        if (entity == null) {
            throw new RuntimeException("异常单不存在");
        }
        PayException patch = new PayException();
        patch.setId(id);
        patch.setStatus(status);
        patch.setResolution(resolution);
        patch.setResolvedBy(operatorId);
        patch.setResolvedAt(PayException.STATUS_PROCESSING.equals(status) ? null : LocalDateTime.now());
        patch.setUpdateTime(LocalDateTime.now());
        payExceptionMapper.updateById(patch);
    }

    /**
     * 统计待处理异常数量，供后台提示。
     * @return 待处理数量
     */
    public long openCount() {
        Long count = payExceptionMapper.selectCount(new LambdaQueryWrapper<PayException>()
                .eq(PayException::getStatus, PayException.STATUS_OPEN));
        return count == null ? 0L : count;
    }

    /**
     * 组装异常详情，避免各调用点重复拼 map。
     * @param pairs 键值对，按顺序传入
     * @return 详情 map
     */
    public static Map<String, Object> details(Object... pairs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put(String.valueOf(pairs[i]), pairs[i + 1]);
        }
        return map;
    }
}
