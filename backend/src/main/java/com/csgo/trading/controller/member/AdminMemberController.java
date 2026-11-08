package com.csgo.trading.controller.member;

import com.csgo.trading.annotation.OperationLog;
import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.constant.PermissionCodes;
import com.csgo.trading.dto.member.MemberGrantDTO;
import com.csgo.trading.dto.member.MemberPlanUpdateDTO;
import com.csgo.trading.dto.member.MemberRedeemGenerateDTO;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.member.MemberRedeemCodeService;
import com.csgo.trading.service.member.MemberService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.member.MemberPlanVO;
import com.csgo.trading.vo.member.MemberRedeemCodeVO;
import com.csgo.trading.vo.member.MemberSnapshotVO;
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
 * 后台会员管理接口。
 * <p>
 * 路径 {@code /api/admin/member}。权益额度、兑换码与会员授权分别对应三个权限码，
 * 便于把运营与系统管理职责拆给不同角色。
 * </p>
 */
@Tag(name = "会员管理", description = "会员权益额度、兑换码与会员授权")
@RestController
@RequestMapping("/api/admin/member")
@RequiredArgsConstructor
@CrossOrigin
public class AdminMemberController {

    private final MemberPlanService memberPlanService;
    private final MemberRedeemCodeService memberRedeemCodeService;
    private final MemberService memberService;

    @Operation(summary = "全部会员档位")
    @GetMapping("/plans")
    @RequirePermission(PermissionCodes.MEMBER_PLAN)
    public Result<List<MemberPlanVO>> plans() {
        return Result.success(memberPlanService.listAll());
    }

    @Operation(summary = "修改会员权益额度")
    @PutMapping("/plans")
    @RequirePermission(PermissionCodes.MEMBER_PLAN)
    @OperationLog(value = "修改会员权益", description = "管理员调整会员额度")
    public Result<MemberPlanVO> updatePlan(@Valid @RequestBody MemberPlanUpdateDTO dto) {
        return Result.success(memberPlanService.update(dto));
    }

    @Operation(summary = "批量生成兑换码")
    @PostMapping("/codes/generate")
    @RequirePermission(PermissionCodes.MEMBER_CODE)
    @OperationLog(value = "生成兑换码", description = "管理员批量生成会员兑换码")
    public Result<List<MemberRedeemCodeVO>> generate(@Valid @RequestBody MemberRedeemGenerateDTO dto) {
        return Result.success(memberRedeemCodeService.generate(dto, UserContext.getUserId()));
    }

    @Operation(summary = "分页查询兑换码")
    @GetMapping("/codes/page")
    @RequirePermission(PermissionCodes.MEMBER_CODE)
    public Result<PageResult<MemberRedeemCodeVO>> codePage(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "等级") @RequestParam(required = false) String level,
            @Parameter(description = "状态") @RequestParam(required = false) String status,
            @Parameter(description = "兑换码或批次关键字") @RequestParam(required = false) String keyword) {
        return Result.success(memberRedeemCodeService.page(current, size, level, status, keyword));
    }

    @Operation(summary = "停用兑换码")
    @PutMapping("/codes/{id}/disable")
    @RequirePermission(PermissionCodes.MEMBER_CODE)
    @OperationLog(value = "停用兑换码", description = "管理员停用会员兑换码")
    public Result<Void> disableCode(@Parameter(description = "兑换码 ID") @PathVariable Long id) {
        memberRedeemCodeService.disable(id);
        return Result.success();
    }

    @Operation(summary = "为用户开通或续期会员")
    @PutMapping("/users/{userId}/membership")
    @RequirePermission(PermissionCodes.MEMBER_GRANT)
    @OperationLog(value = "会员授权", description = "管理员为用户开通会员")
    public Result<MemberSnapshotVO> grant(@Parameter(description = "用户 ID") @PathVariable Long userId,
                                          @Valid @RequestBody MemberGrantDTO dto) {
        return Result.success(memberService.grant(userId, dto, UserContext.getUserId()));
    }
}
