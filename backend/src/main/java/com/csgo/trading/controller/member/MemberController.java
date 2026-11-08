package com.csgo.trading.controller.member;

import com.csgo.trading.common.Result;
import com.csgo.trading.dto.member.MemberRedeemDTO;
import com.csgo.trading.dto.payment.PayOrderCreateDTO;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.member.MemberRedeemCodeService;
import com.csgo.trading.service.member.MemberService;
import com.csgo.trading.service.payment.PaymentOrderService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.member.MemberPlanVO;
import com.csgo.trading.vo.member.MemberRedeemResultVO;
import com.csgo.trading.vo.member.MemberSnapshotVO;
import com.csgo.trading.vo.payment.PayOrderCreateVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 会员中心接口。
 * <p>
 * 路径 {@code /api/member}，已登录用户可访问。提供档位展示、当前会员快照、
 * 兑换码核销与会员档位支付下单。
 * </p>
 */
@Tag(name = "会员中心", description = "会员档位、当前会员、兑换码核销、支付下单")
@RestController
@RequestMapping("/api/member")
@RequiredArgsConstructor
@CrossOrigin
public class MemberController {

    private final MemberPlanService memberPlanService;
    private final MemberService memberService;
    private final MemberRedeemCodeService memberRedeemCodeService;
    private final PaymentOrderService paymentOrderService;

    @Operation(summary = "上架的会员档位")
    @GetMapping("/plans")
    public Result<List<MemberPlanVO>> plans() {
        return Result.success(memberPlanService.listEnabled());
    }

    @Operation(summary = "当前会员快照")
    @GetMapping("/me")
    public Result<MemberSnapshotVO> me() {
        return Result.success(memberService.snapshot(UserContext.getUserId()));
    }

    @Operation(summary = "核销会员兑换码")
    @PostMapping("/redeem")
    public Result<MemberRedeemResultVO> redeem(@Valid @RequestBody MemberRedeemDTO dto) {
        return Result.success(memberRedeemCodeService.redeem(UserContext.getUserId(), dto.getCode()));
    }

    @Operation(summary = "AI 使用次数（预留）")
    @GetMapping("/me/ai-usage")
    public Result<Map<String, Object>> aiUsage() {
        Long userId = UserContext.getUserId();
        MemberSnapshotVO snapshot = memberService.snapshot(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("used", snapshot.getUsage().getAiUsed());
        data.put("limit", snapshot.getUsage().getAiMonthlyLimit());
        data.put("enforced", false);
        data.put("hint", "AI 功能尚未开放，本额度仅作预留");
        return Result.success(data);
    }

    @Operation(summary = "会员档位支付下单")
    @PostMapping("/pay/order")
    public Result<PayOrderCreateVO> createPayOrder(@Valid @RequestBody PayOrderCreateDTO dto) {
        return Result.success(paymentOrderService.createMemberPlanOrder(
                UserContext.getUserId(), dto.getLevel(), dto.getMonths()));
    }
}
