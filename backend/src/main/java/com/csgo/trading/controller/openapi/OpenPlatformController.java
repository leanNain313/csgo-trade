package com.csgo.trading.controller.openapi;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.common.Result;
import com.csgo.trading.dto.openapi.OpenApiEndpointDocDTO;
import com.csgo.trading.dto.openapi.OpenApiEndpointRateLimitDTO;
import com.csgo.trading.dto.openapi.OpenApiEndpointStatusDTO;
import com.csgo.trading.dto.openapi.OpenApiIpWhitelistSaveDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenAllowAllIpDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenCreateDTO;
import com.csgo.trading.dto.openapi.OpenApiTokenStatusDTO;
import com.csgo.trading.service.openapi.OpenApiCallLogService;
import com.csgo.trading.service.openapi.OpenApiEndpointService;
import com.csgo.trading.service.openapi.OpenApiIpWhitelistService;
import com.csgo.trading.service.openapi.OpenApiTokenService;
import com.csgo.trading.vo.openapi.OpenApiCallLogVO;
import com.csgo.trading.vo.openapi.OpenApiEndpointVO;
import com.csgo.trading.vo.openapi.OpenApiIpWhitelistVO;
import com.csgo.trading.vo.openapi.OpenApiTokenCreatedVO;
import com.csgo.trading.vo.openapi.OpenApiTokenVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.constant.PermissionCodes;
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

import java.util.List;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 开放平台管理接口。
 * <p>
 * 路径 {@code /api/open-platform}，只给已登录管理员使用。负责接口开放状态、限流、文档、令牌、按令牌的 IP 白名单和调用日志。
 * 本控制器不记开放调用日志，避免和外部调用审计混在一起。
 * </p>
 */
@Tag(name = "开放平台管理", description = "接口、令牌、IP 白名单与调用日志")
@RestController
@RequestMapping("/api/open-platform")
@RequiredArgsConstructor
@CrossOrigin
@RequirePermission({PermissionCodes.OPENAPI_ENDPOINT, PermissionCodes.OPENAPI_TOKEN, PermissionCodes.OPENAPI_LOG})
public class OpenPlatformController {
    private final OpenApiEndpointService openApiEndpointService;
    private final OpenApiTokenService openApiTokenService;
    private final OpenApiIpWhitelistService openApiIpWhitelistService;
    private final OpenApiCallLogService openApiCallLogService;

    /**
     * 查询全部开放接口，含已关闭的。
     * <p>
     * 权限：管理员。路径是唯一标识，列表按排序返回。
     * </p>
     * @return 接口列表
     */
    @Operation(summary = "查询开放接口")
    @GetMapping("/apis")
    public Result<List<OpenApiEndpointVO>> apis() {
        return Result.success(openApiEndpointService.list());
    }

    /**
     * 开放或关闭接口。用路径定位。
     * <p>
     * 权限：管理员。关闭后外部调用返回 403，不消耗该接口限流额度。
     * </p>
     * @param dto 路径和目标状态
     * @return 空成功
     */
    @Operation(summary = "开放或关闭接口")
    @PutMapping("/apis/status")
    public Result<Void> updateApiStatus(@Valid @RequestBody OpenApiEndpointStatusDTO dto) {
        openApiEndpointService.updateStatus(dto);
        return Result.success();
    }

    /**
     * 修改接口限流。额度是每个令牌每分钟可调用次数。
     * @param dto 路径和每分钟次数
     * @return 空成功
     */
    @Operation(summary = "修改接口限流")
    @PutMapping("/apis/rate-limit")
    public Result<Void> updateApiRateLimit(@Valid @RequestBody OpenApiEndpointRateLimitDTO dto) {
        openApiEndpointService.updateRateLimit(dto);
        return Result.success();
    }

    /**
     * 修改接口名称和文档。路径不能改。
     * @param dto 名称、摘要、说明、参数和响应文档
     * @return 空成功
     */
    @Operation(summary = "修改接口文档")
    @PutMapping("/apis/doc")
    public Result<Void> updateApiDoc(@Valid @RequestBody OpenApiEndpointDocDTO dto) {
        openApiEndpointService.updateDoc(dto);
        return Result.success();
    }

    /**
     * 分页查询令牌。
     * <p>
     * 权限：管理员。不返回明文和摘要。
     * </p>
     * @param current 页码
     * @param size 每页条数
     * @param keyword 名称关键字，可空
     * @return 令牌分页
     */
    @Operation(summary = "分页查询开放平台令牌")
    @GetMapping("/tokens/page")
    public Result<PageResult<OpenApiTokenVO>> tokenPage(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "名称关键字") @RequestParam(required = false) String keyword) {
        return Result.success(openApiTokenService.page(current, size, keyword));
    }

    /**
     * 创建令牌。响应中的 plainToken 只此一次。
     * <p>
     * 权限：管理员。未开启全 IP 开放时，新令牌在添加 IP 之前不能调用开放接口。
     * </p>
     * @param dto 名称与备注
     * @return 含明文的令牌
     */
    @Operation(summary = "创建开放平台令牌")
    @PostMapping("/tokens")
    public Result<OpenApiTokenCreatedVO> createToken(@Valid @RequestBody OpenApiTokenCreateDTO dto) {
        return Result.success(openApiTokenService.create(dto));
    }

    /**
     * 启用或停用令牌。
     * @param id 令牌 ID
     * @param dto 目标状态
     * @return 空成功
     */
    @Operation(summary = "启用或停用开放平台令牌")
    @PutMapping("/tokens/{id}/status")
    public Result<Void> updateTokenStatus(
            @Parameter(description = "令牌 ID") @PathVariable Long id,
            @Valid @RequestBody OpenApiTokenStatusDTO dto) {
        openApiTokenService.updateStatus(id, dto);
        return Result.success();
    }

    /**
     * 设置令牌是否对全部 IP 开放。
     * 打开后不再校验白名单；关闭后恢复白名单，已登记 IP 仍在。
     * @param id 令牌 ID
     * @param dto 1 全 IP 开放，0 仅白名单
     * @return 空成功
     */
    @Operation(summary = "设置令牌是否全 IP 开放")
    @PutMapping("/tokens/{id}/allow-all-ip")
    public Result<Void> updateAllowAllIp(
            @Parameter(description = "令牌 ID") @PathVariable Long id,
            @Valid @RequestBody OpenApiTokenAllowAllIpDTO dto) {
        openApiTokenService.updateAllowAllIp(id, dto);
        return Result.success();
    }

    /**
     * 重置令牌明文。旧明文立即失效。
     * @param id 令牌 ID
     * @return 含新明文的令牌
     */
    @Operation(summary = "重置开放平台令牌")
    @PostMapping("/tokens/{id}/reset")
    public Result<OpenApiTokenCreatedVO> resetToken(@Parameter(description = "令牌 ID") @PathVariable Long id) {
        return Result.success(openApiTokenService.reset(id));
    }

    /**
     * 分页查询 IP 白名单。
     * @param current 页码
     * @param size 每页条数
     * @param tokenId 令牌 ID，可空
     * @return 白名单分页
     */
    @Operation(summary = "分页查询 IP 白名单")
    @GetMapping("/ip-whitelist/page")
    public Result<PageResult<OpenApiIpWhitelistVO>> whitelistPage(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "令牌 ID，可空") @RequestParam(required = false) Long tokenId) {
        return Result.success(openApiIpWhitelistService.page(current, size, tokenId));
    }

    /**
     * 为令牌新增 IP。
     * @param dto 令牌、IP、备注
     * @return 空成功
     */
    @Operation(summary = "新增 IP 白名单")
    @PostMapping("/ip-whitelist")
    public Result<Void> createWhitelist(@Valid @RequestBody OpenApiIpWhitelistSaveDTO dto) {
        openApiIpWhitelistService.create(dto);
        return Result.success();
    }

    /**
     * 删除一条 IP 白名单。
     * @param id 白名单 ID
     * @return 空成功
     */
    @Operation(summary = "删除 IP 白名单")
    @DeleteMapping("/ip-whitelist/{id}")
    public Result<Void> deleteWhitelist(@Parameter(description = "白名单 ID") @PathVariable Long id) {
        openApiIpWhitelistService.delete(id);
        return Result.success();
    }

    /**
     * 分页查询调用日志。视图不含返回结果。
     * @param current 页码
     * @param size 每页条数
     * @param tokenId 令牌 ID，可空
     * @param apiName 接口名称，可空
     * @param status SUCCESS 或 FAIL，可空
     * @param startDate 起始日，可空
     * @param endDate 结束日，可空
     * @return 日志分页
     */
    @Operation(summary = "分页查询开放平台调用日志")
    @GetMapping("/call-logs/page")
    public Result<PageResult<OpenApiCallLogVO>> callLogPage(
            @Parameter(description = "页码，从 1 开始") @RequestParam(defaultValue = "1") Long current,
            @Parameter(description = "每页条数") @RequestParam(defaultValue = "10") Long size,
            @Parameter(description = "令牌 ID") @RequestParam(required = false) Long tokenId,
            @Parameter(description = "接口名称") @RequestParam(required = false) String apiName,
            @Parameter(description = "SUCCESS 或 FAIL") @RequestParam(required = false) String status,
            @Parameter(description = "起始日 yyyy-MM-dd") @RequestParam(required = false) String startDate,
            @Parameter(description = "结束日 yyyy-MM-dd") @RequestParam(required = false) String endDate) {
        return Result.success(openApiCallLogService.page(current, size, tokenId, apiName, status, startDate, endDate));
    }
}
