package com.csgo.trading.service.payment;

import cn.hutool.core.util.StrUtil;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.internal.util.AlipaySignature;
import com.alipay.api.domain.AlipayTradeCloseModel;
import com.alipay.api.domain.AlipayTradePagePayModel;
import com.alipay.api.domain.AlipayTradeQueryModel;
import com.alipay.api.request.AlipayTradeCloseRequest;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradeQueryRequest;
import com.alipay.api.response.AlipayTradeCloseResponse;
import com.alipay.api.response.AlipayTradePagePayResponse;
import com.alipay.api.response.AlipayTradeQueryResponse;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.config.properties.PayProperties;
import com.csgo.trading.entity.member.MemberPlan;
import com.csgo.trading.entity.payment.PayChannelConfig;
import com.csgo.trading.entity.payment.PayException;
import com.csgo.trading.entity.payment.PayOrder;
import com.csgo.trading.entity.payment.PayRecord;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.enums.MemberLevel;
import com.csgo.trading.mapper.payment.PayOrderMapper;
import com.csgo.trading.mapper.payment.PayRecordMapper;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.vo.payment.PayOrderCreateVO;
import com.csgo.trading.vo.payment.PayOrderVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 会员支付订单服务：下单、订单查询、主动查单与异步通知处理。
 * <p>
 * 下单金额只按会员档位表价格计算；同一用户对同一档位、同一时长已有未过期的未支付订单时直接复用，
 * 不重复建单。支付结果只认验签通过的通知或 {@code alipay.trade.query} 的返回，
 * 同步回跳页面仅用于展示，前端必须靠查询接口确认状态。
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentOrderService {

    /** 支付宝交易成功状态 */
    public static final String TRADE_SUCCESS = "TRADE_SUCCESS";
    /** 支付宝交易完成状态 */
    public static final String TRADE_FINISHED = "TRADE_FINISHED";
    /** 支付宝交易已关闭状态 */
    public static final String TRADE_CLOSED = "TRADE_CLOSED";
    /** 电脑网站支付唯一支持的产品码 */
    private static final String PRODUCT_CODE = "FAST_INSTANT_TRADE_PAY";
    private static final DateTimeFormatter ALIPAY_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> UNPAID_STATUSES =
            List.of(PayOrder.STATUS_CREATED, PayOrder.STATUS_PAYING);
    private static final List<String> SETTLED_STATUSES = List.of(
            PayOrder.STATUS_PAID, PayOrder.STATUS_REFUNDING,
            PayOrder.STATUS_PART_REFUNDED, PayOrder.STATUS_REFUNDED);

    private final PayOrderMapper payOrderMapper;
    private final PayRecordMapper payRecordMapper;
    private final UserMapper userMapper;
    private final PayOrderNumberService payOrderNumberService;
    private final PayChannelConfigService payChannelConfigService;
    private final PaySettlementService paySettlementService;
    private final PayExceptionService payExceptionService;
    private final MemberPlanService memberPlanService;
    private final PayProperties payProperties;
    private final ObjectMapper objectMapper;

    /**
     * 创建或复用会员档位支付订单，并返回支付宝收银台表单。
     * @param userId 下单用户
     * @param level 目标会员等级，FREE 不允许下单
     * @param months 购买月数，为空按 1 个月
     * @return 订单号、金额与表单 HTML
     */
    @Transactional(rollbackFor = Exception.class)
    public PayOrderCreateVO createMemberPlanOrder(Long userId, String level, Integer months) {
        if (userId == null) {
            throw new RuntimeException("请先登录");
        }
        if (!payProperties.isEnabled()) {
            throw new RuntimeException("支付功能暂未开放，请使用兑换码开通");
        }
        MemberLevel target = MemberLevel.fromName(level);
        if (target == MemberLevel.FREE) {
            throw new RuntimeException("免费档位无需支付，请选择 PLUS 或 PRO");
        }
        int durationMonths = months == null ? 1 : months;
        if (durationMonths < 1 || durationMonths > payProperties.getMaxDurationMonths()) {
            throw new RuntimeException("购买月数需在 1 到 " + payProperties.getMaxDurationMonths() + " 之间");
        }
        MemberPlan plan = memberPlanService.planByLevel(target.name());
        if (plan.getStatus() == null || plan.getStatus() != 1) {
            throw new RuntimeException("该会员档位已下架");
        }
        BigDecimal unitPrice = plan.getPriceMonth();
        if (unitPrice == null || unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("该会员档位价格未配置，请联系管理员");
        }
        BigDecimal amount = unitPrice.multiply(BigDecimal.valueOf(durationMonths))
                .setScale(2, RoundingMode.HALF_UP);

        PayOrder order = findReusableOrder(userId, target.name(), durationMonths);
        boolean reused = order != null;
        if (order == null) {
            LocalDateTime now = LocalDateTime.now();
            order = new PayOrder();
            order.setOrderNo(payOrderNumberService.nextOrderNo());
            order.setUserId(userId);
            order.setPlanLevel(target.name());
            order.setDurationMonths(durationMonths);
            order.setSubject(buildSubject(plan, durationMonths));
            order.setAmount(amount);
            order.setStatus(PayOrder.STATUS_CREATED);
            order.setExpireTime(now.plusMinutes(payProperties.getOrderExpireMinutes()));
            order.setCreateTime(now);
            order.setUpdateTime(now);
            payOrderMapper.insert(order);
            createWaitRecord(order);
        }
        String payFormHtml = buildPayForm(order);
        if (PayOrder.STATUS_CREATED.equals(order.getStatus())) {
            LocalDateTime now = LocalDateTime.now();
            payOrderMapper.update(null, new LambdaUpdateWrapper<PayOrder>()
                    .eq(PayOrder::getId, order.getId())
                    .eq(PayOrder::getStatus, PayOrder.STATUS_CREATED)
                    .set(PayOrder::getStatus, PayOrder.STATUS_PAYING)
                    .set(PayOrder::getUpdateTime, now));
            order.setStatus(PayOrder.STATUS_PAYING);
        }
        PayOrderCreateVO vo = new PayOrderCreateVO();
        vo.setOrderNo(order.getOrderNo());
        vo.setAmount(order.getAmount());
        vo.setStatus(order.getStatus());
        vo.setExpireTime(order.getExpireTime());
        vo.setPayFormHtml(payFormHtml);
        vo.setReused(reused);
        return vo;
    }

    /**
     * 查询当前用户自己的订单。
     * @param userId 用户 ID
     * @param orderNo 商户订单号
     * @return 订单信息
     */
    public PayOrderVO myOrder(Long userId, String orderNo) {
        return toVO(requireOwnOrder(userId, orderNo), false);
    }

    /**
     * 当前用户最近订单列表。
     * @param userId 用户 ID
     * @param limit 条数上限
     * @return 订单列表
     */
    public List<PayOrderVO> myOrders(Long userId, Integer limit) {
        int size = limit == null || limit < 1 ? 10 : Math.min(limit, 50);
        List<PayOrder> orders = payOrderMapper.selectList(new LambdaQueryWrapper<PayOrder>()
                .eq(PayOrder::getUserId, userId)
                .orderByDesc(PayOrder::getId)
                .last("LIMIT " + size));
        List<PayOrderVO> list = new ArrayList<>();
        for (PayOrder order : orders) {
            list.add(toVO(order, false));
        }
        return list;
    }

    /**
     * 主动向支付宝查询订单状态并同步本地。支付页轮询超时或用户手动刷新时调用。
     * @param userId 用户 ID
     * @param orderNo 商户订单号
     * @return 同步后的订单信息
     */
    public PayOrderVO syncWithChannel(Long userId, String orderNo) {
        PayOrder order = requireOwnOrder(userId, orderNo);
        OrderTradeState state = queryTrade(order.getOrderNo());
        applyTradeState(order, state);
        PayOrder latest = paySettlementService.findByOrderNo(orderNo);
        return toVO(latest == null ? order : latest, false);
    }

    /**
     * 处理支付宝异步通知。
     * <p>
     * 先验签，再核对 app_id、商户订单号与金额，最后靠条件更新保证只落账一次。
     * 验签失败或 app_id 不符返回 failure 让支付宝重试；已经处理过、未知订单、
     * 金额不符等不可通过重试解决的问题返回 success 并登记异常，避免无意义重试。
     * </p>
     * @param params 通知表单参数
     * @return 应答给支付宝的字符串 success 或 failure
     */
    public String handleNotify(Map<String, String> params) {
        try {
            if (!payChannelConfigService.ready()) {
                log.warn("收到支付宝异步通知，但支付渠道未就绪，忽略");
                return "failure";
            }
            PayChannelConfig config = payChannelConfigService.requireConfig();
            boolean verified = AlipaySignature.rsaCheckV1(params, payChannelConfigService.publicKey(),
                    payChannelConfigService.charset(), payChannelConfigService.signType());
            if (!verified) {
                payExceptionService.record(null, null, null, PayException.TYPE_SIGN_INVALID, null, null,
                        PayExceptionService.details("raw", params));
                return "failure";
            }
            String appId = params.get("app_id");
            if (StrUtil.isBlank(appId) || !appId.equals(config.getAppId())) {
                payExceptionService.record(params.get("out_trade_no"), null, null,
                        PayException.TYPE_APP_ID_MISMATCH, null, null,
                        PayExceptionService.details("appId", appId, "expected", config.getAppId()));
                return "failure";
            }
            String tradeStatus = params.get("trade_status");
            String outTradeNo = params.get("out_trade_no");
            if (StrUtil.isBlank(outTradeNo)) {
                return "failure";
            }
            PayOrder order = paySettlementService.findByOrderNo(outTradeNo);
            if (order == null) {
                payExceptionService.record(outTradeNo, null, null, PayException.TYPE_UNKNOWN_ORDER,
                        null, parseAmount(params.get("total_amount")),
                        PayExceptionService.details("tradeStatus", tradeStatus));
                return "success";
            }
            if (!TRADE_SUCCESS.equals(tradeStatus) && !TRADE_FINISHED.equals(tradeStatus)) {
                return "success";
            }
            if (SETTLED_STATUSES.contains(order.getStatus())) {
                return "success";
            }
            String payload = toJson(params);
            boolean settled = paySettlementService.settlePaid(order, params.get("trade_no"),
                    parseAmount(params.get("total_amount")), payload);
            if (!settled) {
                paySettlementService.markRecordAbnormal(outTradeNo, payload);
            }
            return "success";
        } catch (Exception e) {
            log.error("处理支付宝异步通知失败: {}", e.getMessage(), e);
            return "failure";
        }
    }

    /**
     * 关闭超时未支付订单。关闭前先向支付宝确认，已付款的订单改为落账而不是关闭。
     * @return 本地关闭的订单数
     */
    public int closeExpiredOrders() {
        LocalDateTime deadline = LocalDateTime.now().minusMinutes(Math.max(payProperties.getCloseAfterMinutes(), 1));
        List<PayOrder> orders = payOrderMapper.selectList(new LambdaQueryWrapper<PayOrder>()
                .in(PayOrder::getStatus, UNPAID_STATUSES)
                .lt(PayOrder::getExpireTime, deadline)
                .orderByAsc(PayOrder::getId)
                .last("LIMIT 100"));
        int closed = 0;
        for (PayOrder order : orders) {
            OrderTradeState state = queryTrade(order.getOrderNo());
            if (state == null) {
                continue;
            }
            if (state.paid()) {
                applyTradeState(order, state);
                continue;
            }
            closeOnChannel(order.getOrderNo());
            if (paySettlementService.markClosed(order.getOrderNo())) {
                closed++;
            }
        }
        return closed;
    }

    /**
     * 对最近仍未支付的订单逐一查单，把渠道已收款但本地未落账的情况补上。
     * @return 本次补记成功的订单数
     */
    public int syncPendingPayments() {
        LocalDateTime start = LocalDateTime.now().minusHours(24);
        List<PayOrder> orders = payOrderMapper.selectList(new LambdaQueryWrapper<PayOrder>()
                .in(PayOrder::getStatus, UNPAID_STATUSES)
                .ge(PayOrder::getCreateTime, start)
                .orderByAsc(PayOrder::getId)
                .last("LIMIT 100"));
        int settled = 0;
        for (PayOrder order : orders) {
            OrderTradeState state = queryTrade(order.getOrderNo());
            if (state != null && state.paid() && applyTradeState(order, state)) {
                settled++;
            }
        }
        return settled;
    }

    /**
     * 后台订单分页。
     * @param current 页码
     * @param size 每页条数
     * @param status 状态，可空
     * @param keyword 订单号或用户名关键字，可空
     * @return 分页结果
     */
    public PageResult<PayOrderVO> page(Long current, Long size, String status, String keyword) {
        long pageNo = current == null || current < 1 ? 1 : current;
        long pageSize = size == null || size < 1 ? 10 : Math.min(size, 100);
        LambdaQueryWrapper<PayOrder> wrapper = new LambdaQueryWrapper<PayOrder>()
                .eq(StrUtil.isNotBlank(status), PayOrder::getStatus, status)
                .orderByDesc(PayOrder::getId);
        if (StrUtil.isNotBlank(keyword)) {
            String trimmed = keyword.trim();
            wrapper.and(w -> w.like(PayOrder::getOrderNo, trimmed).or().eq(PayOrder::getUserId, parseLong(trimmed)));
        }
        Page<PayOrder> page = payOrderMapper.selectPage(new Page<>(pageNo, pageSize), wrapper);
        Map<Long, String> usernames = usernameMap(page.getRecords());
        List<PayOrderVO> records = new ArrayList<>();
        for (PayOrder order : page.getRecords()) {
            PayOrderVO vo = toVO(order, true);
            vo.setUsername(usernames.get(order.getUserId()));
            records.add(vo);
        }
        return PageResult.of(records, page.getTotal(), pageNo, pageSize);
    }

    /**
     * 判断支付是否可用，供前端决定是否展示在线支付入口。
     * @return 可拉起支付时返回 true
     */
    public boolean payReady() {
        return payChannelConfigService.ready();
    }

    /**
     * 按订单号取订单，不存在时抛出业务异常。
     * @param orderNo 商户订单号
     * @return 订单
     */
    public PayOrder requireOrder(String orderNo) {
        PayOrder order = paySettlementService.findByOrderNo(orderNo);
        if (order == null) {
            throw new RuntimeException("订单不存在");
        }
        return order;
    }

    /**
     * 应用渠道查询结果：已收款则落账，已关闭则本地关闭。
     * @param order 订单
     * @param state 渠道状态
     * @return 是否完成落账
     */
    private boolean applyTradeState(PayOrder order, OrderTradeState state) {
        if (state == null) {
            return false;
        }
        if (state.paid()) {
            PayOrder latest = paySettlementService.findByOrderNo(order.getOrderNo());
            PayOrder current = latest == null ? order : latest;
            if (SETTLED_STATUSES.contains(current.getStatus())) {
                return false;
            }
            return paySettlementService.settlePaid(current, state.tradeNo(), state.amount(), state.raw());
        }
        if (state.closed() && UNPAID_STATUSES.contains(order.getStatus())) {
            paySettlementService.markClosed(order.getOrderNo());
        }
        return false;
    }

    /**
     * 调用统一收单交易查询接口。渠道明确返回交易不存在时视为未付款。
     * @param orderNo 商户订单号
     * @return 渠道状态，调用异常时返回 null 表示无法判定
     */
    private OrderTradeState queryTrade(String orderNo) {
        try {
            AlipayClient client = payChannelConfigService.requireClient();
            AlipayTradeQueryRequest request = new AlipayTradeQueryRequest();
            AlipayTradeQueryModel model = new AlipayTradeQueryModel();
            model.setOutTradeNo(orderNo);
            request.setBizModel(model);
            AlipayTradeQueryResponse response = client.execute(request);
            String raw = response.getBody();
            if (response.isSuccess()) {
                String status = response.getTradeStatus();
                BigDecimal amount = parseAmount(response.getTotalAmount());
                boolean paid = TRADE_SUCCESS.equals(status) || TRADE_FINISHED.equals(status);
                return new OrderTradeState(paid, TRADE_CLOSED.equals(status), response.getTradeNo(), amount, raw);
            }
            if ("ACQ.TRADE_NOT_EXIST".equals(response.getSubCode())) {
                return new OrderTradeState(false, false, null, null, raw);
            }
            payExceptionService.record(orderNo, null, null, PayException.TYPE_CHANNEL_ERROR,
                    null, null, PayExceptionService.details("action", "trade.query",
                            "subCode", response.getSubCode(), "subMsg", response.getSubMsg()));
            return null;
        } catch (AlipayApiException e) {
            if (e.getErrMsg() != null && e.getErrMsg().contains("TRADE_NOT_EXIST")) {
                return new OrderTradeState(false, false, null, null, e.getErrMsg());
            }
            payExceptionService.record(orderNo, null, null, PayException.TYPE_CHANNEL_ERROR,
                    null, null, PayExceptionService.details("action", "trade.query",
                            "errCode", e.getErrCode(), "errMsg", e.getErrMsg()));
            log.warn("查询支付宝交易失败 orderNo={}: {}", orderNo, e.getMessage());
            return null;
        } catch (RuntimeException e) {
            log.warn("查询支付宝交易失败 orderNo={}: {}", orderNo, e.getMessage());
            return null;
        }
    }

    /**
     * 调用关闭交易接口。交易不存在或无权限时可忽略，本地仍按超时关闭。
     * @param orderNo 商户订单号
     */
    private void closeOnChannel(String orderNo) {
        try {
            AlipayClient client = payChannelConfigService.requireClient();
            AlipayTradeCloseRequest request = new AlipayTradeCloseRequest();
            AlipayTradeCloseModel model = new AlipayTradeCloseModel();
            model.setOutTradeNo(orderNo);
            request.setBizModel(model);
            AlipayTradeCloseResponse response = client.execute(request);
            if (!response.isSuccess()) {
                log.info("关闭支付宝交易未成功 orderNo={} subCode={}", orderNo, response.getSubCode());
            }
        } catch (AlipayApiException e) {
            log.info("关闭支付宝交易异常 orderNo={}: {}", orderNo, e.getMessage());
        } catch (RuntimeException e) {
            log.info("关闭支付宝交易跳过 orderNo={}: {}", orderNo, e.getMessage());
        }
    }

    /**
     * 生成电脑网站支付的收银台表单。
     * @param order 订单
     * @return 表单 HTML
     */
    private String buildPayForm(PayOrder order) {
        AlipayClient client = payChannelConfigService.requireClient();
        PayChannelConfig config = payChannelConfigService.requireConfig();
        AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
        request.setNotifyUrl(config.getNotifyUrl());
        request.setReturnUrl(config.getReturnUrl());
        AlipayTradePagePayModel model = new AlipayTradePagePayModel();
        model.setOutTradeNo(order.getOrderNo());
        model.setTotalAmount(order.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString());
        model.setSubject(order.getSubject());
        model.setProductCode(PRODUCT_CODE);
        model.setTimeExpire(order.getExpireTime().format(ALIPAY_TIME));
        request.setBizModel(model);
        try {
            AlipayTradePagePayResponse response = client.pageExecute(request, "POST");
            String html = response.getBody();
            if (StrUtil.isBlank(html)) {
                throw new RuntimeException("拉起支付宝收银台失败：" + StrUtil.blankToDefault(response.getSubMsg(), "未返回表单"));
            }
            return html;
        } catch (AlipayApiException e) {
            log.warn("生成支付宝支付表单失败 orderNo={}: {}", order.getOrderNo(), e.getMessage());
            throw new RuntimeException("拉起支付失败，请稍后重试");
        }
    }

    /**
     * 查找可复用的未支付订单，避免重复下单。
     * @param userId 用户 ID
     * @param level 等级
     * @param months 月数
     * @return 可复用订单，没有时返回 null
     */
    private PayOrder findReusableOrder(Long userId, String level, int months) {
        return payOrderMapper.selectOne(new LambdaQueryWrapper<PayOrder>()
                .eq(PayOrder::getUserId, userId)
                .eq(PayOrder::getPlanLevel, level)
                .eq(PayOrder::getDurationMonths, months)
                .in(PayOrder::getStatus, UNPAID_STATUSES)
                .gt(PayOrder::getExpireTime, LocalDateTime.now())
                .orderByDesc(PayOrder::getId)
                .last("LIMIT 1"));
    }

    /**
     * 下单时同步创建一条等待付款流水，便于通知到达前就能在后台看到尝试记录。
     * @param order 订单
     */
    private void createWaitRecord(PayOrder order) {
        PayRecord record = new PayRecord();
        record.setOrderNo(order.getOrderNo());
        record.setChannel(PayChannelConfig.CHANNEL_ALIPAY);
        record.setOutTradeNo(order.getOrderNo());
        record.setAmount(order.getAmount());
        record.setStatus(PayRecord.STATUS_WAIT_BUYER_PAY);
        record.setCreateTime(LocalDateTime.now());
        record.setUpdateTime(LocalDateTime.now());
        payRecordMapper.insert(record);
    }

    /**
     * 取当前用户自己的订单，他人的订单一律按不存在处理。
     * @param userId 用户 ID
     * @param orderNo 商户订单号
     * @return 订单
     */
    private PayOrder requireOwnOrder(Long userId, String orderNo) {
        PayOrder order = requireOrder(orderNo);
        if (userId == null || !userId.equals(order.getUserId())) {
            throw new RuntimeException("订单不存在");
        }
        return order;
    }

    /**
     * 订单标题，去掉支付宝不接受的符号。
     * @param plan 会员档位
     * @param months 月数
     * @return 订单标题
     */
    private String buildSubject(MemberPlan plan, int months) {
        String name = StrUtil.blankToDefault(plan.getLevelName(), plan.getLevel());
        return (name + "会员" + months + "个月").replaceAll("[/=&<>\"']", " ");
    }

    /**
     * 组装订单展示对象。
     * @param order 订单
     * @param withRefund 是否附带退款金额统计
     * @return 展示对象
     */
    private PayOrderVO toVO(PayOrder order, boolean withRefund) {
        PayOrderVO vo = new PayOrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setPlanLevel(order.getPlanLevel());
        vo.setDurationMonths(order.getDurationMonths());
        vo.setSubject(order.getSubject());
        vo.setAmount(order.getAmount());
        vo.setStatus(order.getStatus());
        vo.setStatusText(statusText(order.getStatus()));
        vo.setExpireTime(order.getExpireTime());
        vo.setPaidTime(order.getPaidTime());
        vo.setCreateTime(order.getCreateTime());
        if (withRefund) {
            vo.setRefundableAmount(order.getAmount());
        }
        return vo;
    }

    /**
     * 状态中文说明。
     * @param status 状态编码
     * @return 中文说明
     */
    private String statusText(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case PayOrder.STATUS_CREATED -> "待支付";
            case PayOrder.STATUS_PAYING -> "支付中";
            case PayOrder.STATUS_PAID -> "已支付";
            case PayOrder.STATUS_CLOSED -> "已关闭";
            case PayOrder.STATUS_REFUNDING -> "退款处理中";
            case PayOrder.STATUS_PART_REFUNDED -> "部分退款";
            case PayOrder.STATUS_REFUNDED -> "已退款";
            default -> status;
        };
    }

    /**
     * 批量取用户名，避免逐条查询。
     * @param orders 订单列表
     * @return userId 到用户名的映射
     */
    private Map<Long, String> usernameMap(List<PayOrder> orders) {
        Set<Long> ids = new HashSet<>();
        for (PayOrder order : orders) {
            if (order.getUserId() != null) {
                ids.add(order.getUserId());
            }
        }
        Map<Long, String> names = new HashMap<>();
        if (ids.isEmpty()) {
            return names;
        }
        List<User> users = userMapper.selectBatchIds(ids);
        for (User user : users) {
            names.put(user.getId(), user.getUsername());
        }
        return names;
    }

    /**
     * 解析金额，格式非法时返回 null，由调用方登记异常。
     * @param text 金额字符串
     * @return 金额
     */
    private BigDecimal parseAmount(String text) {
        if (StrUtil.isBlank(text)) {
            return null;
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 安全解析 long，关键字不是数字时返回 -1，避免把整个查询搞崩。
     * @param text 文本
     * @return 数值
     */
    private long parseLong(String text) {
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    /**
     * 通知参数转 JSON 留存，序列化失败时退化为字符串。
     * @param params 通知参数
     * @return JSON 文本
     */
    private String toJson(Map<String, String> params) {
        try {
            return objectMapper.writeValueAsString(params);
        } catch (Exception e) {
            return String.valueOf(params);
        }
    }

    /**
     * 渠道交易状态。
     * @param paid 是否已收款
     * @param closed 是否已关闭
     * @param tradeNo 渠道交易号
     * @param amount 渠道金额
     * @param raw 原始报文
     */
    private record OrderTradeState(boolean paid, boolean closed, String tradeNo, BigDecimal amount, String raw) {
    }
}
