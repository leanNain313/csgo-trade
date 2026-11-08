package com.csgo.trading.controller.trade;

import com.csgo.trading.annotation.OperationLog;
import com.csgo.trading.common.Result;
import com.csgo.trading.dto.trade.PrincipalAdjustDTO;
import com.csgo.trading.service.trade.ProfileService;
import com.csgo.trading.vo.trade.ProfileOverviewVO;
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

/**
 * 个人中心接口。
 * <p>
 * 提供当前用户的本金、剩余本金、目前总金额，以及库存饰品相对上一轮定时采样的涨跌。
 * 路径前缀 {@code /api/profile}。只允许已登录用户访问自己的数据，不开放给管理员代查。
 * 调整本金会记操作日志。查询不记日志。
 * </p>
 */
@Tag(name = "个人中心", description = "本金、剩余本金、目前总金额与饰品涨跌")
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
@CrossOrigin
public class ProfileController {
    private final ProfileService profileService;

    /**
     * 查询当前用户的个人中心总览。
     * <p>
     * 适用场景：打开个人中心时一次取回本金卡片、公式拆分、涨跌消息和最近流水。
     * 处理步骤：
     * <ol>
     *   <li>从登录态确定用户；</li>
     *   <li>读取本金，扣除卖出净亏损和在库购入价得到剩余本金，再加上实时库存市值得到目前总金额；</li>
     *   <li>附上最近一轮可对比的饰品涨跌。</li>
     * </ol>
     * 权限：已登录。日志：不记录。
     * </p>
     * @return 个人中心总览
     */
    @Operation(summary = "查询个人中心总览")
    @GetMapping("/overview")
    public Result<ProfileOverviewVO> overview() {
        return Result.success(profileService.getOverview());
    }

    /**
     * 增加或减少当前用户的本金。
     * <p>
     * 适用场景：个人中心点击增加本金或减少本金。金额为正，减少后不能小于 0。
     * 处理步骤：
     * <ol>
     *   <li>校验方向和金额；</li>
     *   <li>锁定本金账户并写入流水；</li>
     *   <li>返回调整后的总览，前端不用再查一次。</li>
     * </ol>
     * 权限：已登录，只能改自己的本金。日志：{@link OperationLog}，操作「个人中心」。
     * </p>
     * @param dto 方向、金额和可选备注
     * @return 调整后的个人中心总览
     * @throws RuntimeException 金额不合法或减少后本金为负
     */
    @Operation(summary = "增加或减少本金")
    @PostMapping("/principal")
    @OperationLog(value = "个人中心", description = "调整本金")
    public Result<ProfileOverviewVO> adjustPrincipal(@Valid @RequestBody PrincipalAdjustDTO dto) {
        return Result.success(profileService.adjustPrincipal(dto));
    }
}
