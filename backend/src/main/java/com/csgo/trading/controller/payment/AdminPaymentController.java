package com.csgo.trading.controller.payment;

import com.csgo.trading.annotation.OperationLog;
import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.constant.PermissionCodes;
import com.csgo.trading.dto.payment.PayChannelConfigSaveDTO;
import com.csgo.trading.dto.payment.PayRefundApplyDTO;
import com.csgo.trading.entity.payment.PayException;
import com.csgo.trading.entity.payment.RefundRecord;
import com.csgo.trading.entity.payment.RefundTask;
import com.csgo.trading.service.payment.PayChannelConfigService;
import com.csgo.trading.service.payment.PayExceptionService;
import com.csgo.trading.service.payment.PayRefundService;
import com.csgo.trading.service.payment.PaymentOrderService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.payment.PayChannelConfigVO;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 后台支付管理接口。
 * <p>
 * 路径 {@code /api/admin/pay}。包含订单查询、退款申请与执行、异常单处理以及渠道配置维护。
 * 退款申请只落任务，真正退款由任务执行或对账兜底完成，权限与操作日志独立控制。
 * </p>
 */
@Tag(name = "支付管理", description = "订单、退款、异常与渠道配置")
@RestController
@RequestMapping("/api/admin/pay")
@RequiredArgsConstructor
@CrossOrigin
public class AdminPaymentController {

    private final PaymentOrderService paymentOrderService;
    private final PayRefundService payRefundService;
    private final PayExceptionService payExceptionService;
    private final PayChannelConfigService payChannelConfigService;

    @Operation(summary = "分页查询支付订单")
    @GetMapping("/orders/page")
    @RequirePermission(PermissionCodes.PAY_ORDER)
    public Result<PageResult<PayOrderVO>> orderPage(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "订单状态") @RequestParam(required = false) String status,
            @Parameter(description = "订单号或用户 ID") @RequestParam(required = false) String keyword) {
        return Result.success(paymentOrderService.page(current, size, status, keyword));
    }

    @Operation(summary = "订单下的退款流水")
    @GetMapping("/orders/{orderNo}/refunds")
    @RequirePermission(PermissionCodes.PAY_ORDER)
    public Result<List<RefundRecord>> refunds(@Parameter(description = "商户订单号") @PathVariable String orderNo) {
        return Result.success(payRefundService.recordsOf(orderNo));
    }

    @Operation(summary = "申请退款")
    @PostMapping("/refunds/apply")
    @RequirePermission(PermissionCodes.PAY_ORDER)
    @OperationLog(value = "申请退款", description = "管理员对已支付订单发起退款")
    public Result<RefundTask> applyRefund(@Valid @RequestBody PayRefundApplyDTO dto) {
        return Result.success(payRefundService.apply(dto.getOrderNo(), dto.getAmount(),
                dto.getReason(), UserContext.getUserId()));
    }

    @Operation(summary = "立即执行待退款任务")
    @PostMapping("/refunds/tasks/{id}/execute")
    @RequirePermission(PermissionCodes.PAY_ORDER)
    @OperationLog(value = "执行退款", description = "管理员立即执行一条待退款任务")
    public Result<String> executeRefundTask(@Parameter(description = "任务 ID") @PathVariable Long id) {
        return Result.success(payRefundService.executeTask(id));
    }

    @Operation(summary = "分页查询待退款任务")
    @GetMapping("/refunds/tasks/page")
    @RequirePermission(PermissionCodes.PAY_ORDER)
    public Result<PageResult<RefundTask>> refundTaskPage(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "任务状态") @RequestParam(required = false) String status,
            @Parameter(description = "订单号") @RequestParam(required = false) String orderNo) {
        return Result.success(payRefundService.page(current, size, status, orderNo));
    }

    @Operation(summary = "分页查询支付异常")
    @GetMapping("/exceptions/page")
    @RequirePermission(PermissionCodes.PAY_ORDER)
    public Result<PageResult<PayException>> exceptionPage(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "处理状态") @RequestParam(required = false) String status,
            @Parameter(description = "订单号") @RequestParam(required = false) String orderNo) {
        return Result.success(payExceptionService.page(current, size, status, orderNo));
    }

    @Operation(summary = "处理支付异常")
    @PutMapping("/exceptions/{id}/resolve")
    @RequirePermission(PermissionCodes.PAY_ORDER)
    @OperationLog(value = "处理支付异常", description = "管理员确认支付异常处理结论")
    public Result<Void> resolveException(
            @Parameter(description = "异常单 ID") @PathVariable Long id,
            @Parameter(description = "处理状态") @RequestParam String status,
            @Parameter(description = "处理结论") @RequestParam(required = false) String resolution) {
        payExceptionService.resolve(id, status, resolution, UserContext.getUserId());
        return Result.success();
    }

    @Operation(summary = "支付渠道配置")
    @GetMapping("/channel")
    @RequirePermission(PermissionCodes.PAY_CONFIG)
    public Result<PayChannelConfigVO> channel() {
        return Result.success(payChannelConfigService.describe());
    }

    @Operation(summary = "保存支付渠道配置（含密钥）")
    @PutMapping("/channel")
    @RequirePermission(PermissionCodes.PAY_CONFIG)
    @OperationLog(value = "保存支付配置", description = "管理员更新支付宝渠道配置与密钥")
    public Result<PayChannelConfigVO> saveChannel(@Valid @RequestBody PayChannelConfigSaveDTO dto) {
        return Result.success(payChannelConfigService.save(dto, UserContext.getUserId()));
    }
}
