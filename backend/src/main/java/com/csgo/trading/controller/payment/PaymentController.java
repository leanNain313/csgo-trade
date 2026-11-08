package com.csgo.trading.controller.payment;

import com.csgo.trading.common.Result;
import com.csgo.trading.dto.payment.PayOrderCreateDTO;
import com.csgo.trading.service.payment.PaymentOrderService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.payment.PayOrderCreateVO;
import com.csgo.trading.vo.payment.PayOrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 会员在线支付接口。
 * <p>
 * 路径 {@code /api/pay}。下单只接受会员档位，金额由服务端计算；订单状态查询只允许查看本人订单；
 * 支付页通过 {@code /orders/{orderNo}/sync} 主动向支付宝查单确认最终状态。
 * </p>
 */
@Tag(name = "在线支付", description = "会员档位下单、订单状态查询与主动查单")
@RestController
@RequestMapping("/api/pay")
@RequiredArgsConstructor
@CrossOrigin
public class PaymentController {

    private final PaymentOrderService paymentOrderService;

    @Operation(summary = "支付是否可用")
    @GetMapping("/ready")
    public Result<Map<String, Object>> ready() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("enabled", paymentOrderService.payReady());
        return Result.success(data);
    }

    @Operation(summary = "会员档位下单并获取收银台表单")
    @PostMapping("/orders")
    public Result<PayOrderCreateVO> createOrder(@Valid @RequestBody PayOrderCreateDTO dto) {
        return Result.success(paymentOrderService.createMemberPlanOrder(
                UserContext.getUserId(), dto.getLevel(), dto.getMonths()));
    }

    @Operation(summary = "查询我的订单")
    @GetMapping("/orders/{orderNo}")
    public Result<PayOrderVO> myOrder(@Parameter(description = "商户订单号") @PathVariable String orderNo) {
        return Result.success(paymentOrderService.myOrder(UserContext.getUserId(), orderNo));
    }

    @Operation(summary = "我的最近订单")
    @GetMapping("/orders")
    public Result<List<PayOrderVO>> myOrders(
            @Parameter(description = "条数上限") @RequestParam(defaultValue = "10") Integer limit) {
        return Result.success(paymentOrderService.myOrders(UserContext.getUserId(), limit));
    }

    @Operation(summary = "主动向支付宝查询并同步订单状态")
    @PostMapping("/orders/{orderNo}/sync")
    public Result<PayOrderVO> sync(
            @Parameter(description = "商户订单号") @PathVariable String orderNo) {
        return Result.success(paymentOrderService.syncWithChannel(UserContext.getUserId(), orderNo));
    }
}
