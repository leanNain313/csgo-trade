package com.csgo.trading.vo.payment;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 下单成功后返回给前端的支付信息。
 * <p>
 * {@code payFormHtml} 是支付宝表单 HTML，前端整段渲染后会自动跳转收银台。
 * 订单是否支付成功以服务端查单结果为准，不能根据这个表单直接判定。
 * </p>
 */
@Data
@Schema(description = "支付下单结果")
public class PayOrderCreateVO {
    /** 商户订单号 */
    @Schema(description = "商户订单号")
    private String orderNo;
    /** 订单金额 */
    @Schema(description = "订单金额")
    private BigDecimal amount;
    /** 订单状态 */
    @Schema(description = "订单状态")
    private String status;
    /** 支付超时时间 */
    @Schema(description = "支付超时时间")
    private LocalDateTime expireTime;
    /** 支付宝收银台表单 HTML */
    @Schema(description = "支付宝收银台表单 HTML")
    private String payFormHtml;
    /** 是否为复用的未支付订单 */
    @Schema(description = "是否为复用的未支付订单")
    private Boolean reused;
}
