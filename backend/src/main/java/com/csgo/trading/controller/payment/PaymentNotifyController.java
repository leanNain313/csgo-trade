package com.csgo.trading.controller.payment;

import com.csgo.trading.service.payment.PaymentOrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 支付宝异步通知入口。
 * <p>
 * 该路径在登录白名单内，由支付宝直接 POST 到这里。所有参数都按字符串读取，交给
 * {@link PaymentOrderService#handleNotify} 验签与核对；返回 success 才会让支付宝停止重试。
 * </p>
 */
@Slf4j
@Tag(name = "支付回调", description = "支付宝异步通知")
@RestController
@RequestMapping("/api/pay/notify")
@RequiredArgsConstructor
@CrossOrigin
public class PaymentNotifyController {

    private final PaymentOrderService paymentOrderService;

    @Operation(summary = "支付宝异步通知")
    @PostMapping(value = "/alipay", produces = MediaType.TEXT_PLAIN_VALUE)
    public String alipayNotify(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> raw = request.getParameterMap();
        for (Map.Entry<String, String[]> entry : raw.entrySet()) {
            String[] values = entry.getValue();
            if (values != null && values.length > 0) {
                params.put(entry.getKey(), values[0]);
            }
        }
        return paymentOrderService.handleNotify(params);
    }
}
