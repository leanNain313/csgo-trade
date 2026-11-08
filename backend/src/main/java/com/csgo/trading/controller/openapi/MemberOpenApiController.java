package com.csgo.trading.controller.openapi;

import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.constant.PermissionCodes;
import com.csgo.trading.dto.openapi.OpenApiIpWhitelistSaveDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenAllowAllIpDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenCreateDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenStatusDTO;
import com.csgo.trading.service.openapi.OpenApiIpWhitelistService;
import com.csgo.trading.service.openapi.OpenApiTokenService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.openapi.OpenApiIpWhitelistVO;
import com.csgo.trading.vo.openapi.OpenApiTokenCreatedVO;
import com.csgo.trading.vo.openapi.OpenApiTokenVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 会员自助开放平台令牌接口。
 * <p>
 * 路径 {@code /api/open-api}，登录且具备 {@code openapi:self} 权限的用户可用（普通用户默认拥有）。
 * 是否真的能用取决于会员等级：仅开放接口可用的等级（PLUS 及以上）能创建令牌，
 * 数量与每分钟限流由「会员权益管理」中该等级的配置决定，用户不能自定义限流。
 * </p>
 */
@Tag(name = "我的开放令牌", description = "会员自助管理自己的开放平台令牌与 IP 白名单")
@RestController
@RequestMapping("/api/open-api")
@RequiredArgsConstructor
@CrossOrigin
@RequirePermission(PermissionCodes.OPENAPI_SELF)
public class MemberOpenApiController {

    private final OpenApiTokenService openApiTokenService;
    private final OpenApiIpWhitelistService openApiIpWhitelistService;

    @Operation(summary = "分页查询我的令牌")
    @GetMapping("/tokens/page")
    public Result<PageResult<OpenApiTokenVO>> tokenPage(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "名称关键字") @RequestParam(required = false) String keyword) {
        return Result.success(openApiTokenService.pageMine(UserContext.getUserId(), current, size, keyword));
    }

    @Operation(summary = "创建我的令牌")
    @PostMapping("/tokens")
    public Result<OpenApiTokenCreatedVO> createToken(@Valid @RequestBody OpenApiTokenCreateDTO dto) {
        return Result.success(openApiTokenService.createForUser(UserContext.getUserId(), dto));
    }

    @Operation(summary = "启用或停用我的令牌")
    @PutMapping("/tokens/{id}/status")
    public Result<Void> updateStatus(@Parameter(description = "令牌 ID") @PathVariable Long id,
                                     @Valid @RequestBody OpenApiTokenStatusDTO dto) {
        openApiTokenService.updateStatusMine(UserContext.getUserId(), id, dto);
        return Result.success();
    }

    @Operation(summary = "设置我的令牌是否全 IP 开放")
    @PutMapping("/tokens/{id}/allow-all-ip")
    public Result<Void> updateAllowAllIp(@Parameter(description = "令牌 ID") @PathVariable Long id,
                                         @Valid @RequestBody OpenApiTokenAllowAllIpDTO dto) {
        openApiTokenService.updateAllowAllIpMine(UserContext.getUserId(), id, dto);
        return Result.success();
    }

    @Operation(summary = "重置我的令牌")
    @PostMapping("/tokens/{id}/reset")
    public Result<OpenApiTokenCreatedVO> resetToken(@Parameter(description = "令牌 ID") @PathVariable Long id) {
        return Result.success(openApiTokenService.resetMine(UserContext.getUserId(), id));
    }

    @Operation(summary = "分页查询我的 IP 白名单")
    @GetMapping("/ip-whitelist/page")
    public Result<PageResult<OpenApiIpWhitelistVO>> whitelistPage(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "令牌 ID，可空") @RequestParam(required = false) Long tokenId) {
        return Result.success(openApiIpWhitelistService.pageMine(UserContext.getUserId(), current, size, tokenId));
    }

    @Operation(summary = "为我的令牌新增 IP")
    @PostMapping("/ip-whitelist")
    public Result<Void> createWhitelist(@Valid @RequestBody OpenApiIpWhitelistSaveDTO dto) {
        openApiIpWhitelistService.createForUser(UserContext.getUserId(), dto);
        return Result.success();
    }

    @Operation(summary = "删除我的 IP 白名单")
    @DeleteMapping("/ip-whitelist/{id}")
    public Result<Void> deleteWhitelist(@Parameter(description = "白名单 ID") @PathVariable Long id) {
        openApiIpWhitelistService.deleteForUser(UserContext.getUserId(), id);
        return Result.success();
    }
}
