package com.csgo.trading.controller.user;

import com.csgo.trading.annotation.AuthLog;
import com.csgo.trading.common.Result;
import com.csgo.trading.constant.RequestConstants;
import com.csgo.trading.dto.user.UserLoginDTO;
import com.csgo.trading.dto.user.UserRegisterDTO;
import com.csgo.trading.dto.user.UserResetPasswordDTO;
import com.csgo.trading.service.system.IpLocationService;
import com.csgo.trading.service.user.UserService;
import com.csgo.trading.service.user.VerificationCodeService;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.system.IpLocationVO;
import com.csgo.trading.vo.user.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 用户认证与个人资料接口控制器。
 * <p>
 * 提供用户注册、登录、登出、密码重置、邮箱验证码发送，以及当前登录用户资料查询等
 * 身份认证相关能力。所有接口统一挂载在 {@code /api/user} 路径下。
 * </p>
 * <p>
 * 权限说明：注册、登录、登出、密码重置、发送验证码为公开或半公开接口（无需预先登录）；
 * {@code /me} 接口要求用户已登录。认证相关写操作标注 {@link AuthLog}，
 * 将自动记录认证审计日志（默认不记录密码等敏感参数）。
 * 本控制器无 {@link com.csgo.trading.annotation.RequireAdmin} 限制。
 * </p>
 */
@Tag(name = "用户认证", description = "注册、登录、登出、重置密码、发送验证码与当前用户资料")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@CrossOrigin
public class UserController {

    private final UserService userService;
    private final VerificationCodeService verificationCodeService;
    private final IpLocationService ipLocationService;

    /**
     * 新用户注册账号。
     * <p>
     * 适用场景：用户首次使用系统，通过邮箱+密码（及邮箱验证码）创建账户。
     * 注册成功后自动返回用户基本信息，前端可引导用户直接登录。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验 DTO 必填字段（邮箱、密码、验证码等）；</li>
     *   <li>校验邮箱验证码有效性与匹配性；</li>
     *   <li>检查邮箱是否已被注册；</li>
     *   <li>密码加密后持久化用户记录；</li>
     *   <li>返回脱敏后的用户信息（不含密码）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：公开接口，无需登录。
     * 日志：{@link AuthLog}，类型 {@code REGISTER}，描述「新用户注册」；
     *       默认 {@code recordParams=false}，不记录密码。
     * </p>
     * @param dto 注册请求体，经 {@code @Valid} 校验。须包含 {@code email}（邮箱）、
     *            {@code password}（密码）、{@code code}（邮箱验证码）等字段
     * @return 统一响应 {@link Result}，{@code data} 为 {@link UserVO}，
     *         包含 {@code id}、{@code email}、{@code username}、{@code role} 等字段，
     *         不含密码哈希
     */
    @Operation(summary = "新用户注册账号")
    @PostMapping("/register")
    @AuthLog(type = AuthLog.AuthType.REGISTER, description = "新用户注册")
    public Result<UserVO> register(@Valid @RequestBody UserRegisterDTO dto) {
        return Result.success(userService.register(dto));
    }

    /**
     * 用户登录并获取身份信息。
     * <p>
     * 适用场景：已注册用户通过邮箱+密码登录系统，获取 JWT 或 Session 令牌（由服务层处理），
     * 同时返回用户资料及本次登录的 IP 归属地信息。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验邮箱与密码；</li>
     *   <li>认证通过后生成/刷新登录凭证；</li>
     *   <li>调用 {@link #attachLoginInfo(UserVO, HttpServletRequest)} 附加 IP 归属地；</li>
     *   <li>返回用户 VO（含 loginInfo）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：公开接口，无需预先登录。
     * 日志：{@link AuthLog}，类型 {@code LOGIN}，描述「用户登录系统」；
     *       默认不记录密码参数。
     * </p>
     * @param dto     登录请求体，经 {@code @Valid} 校验。须包含 {@code email} 与 {@code password}
     * @param request HTTP 请求对象，用于解析客户端 IP 及归属地（可能由前置过滤器预填充）
     * @return 统一响应 {@link Result}，{@code data} 为 {@link UserVO}，
     *         除基本用户信息外还包含 {@code loginInfo}（{@link IpLocationVO}，
     *         含 IP、国家、省份、城市、运营商及可读归属地字符串）
     */
    @Operation(summary = "用户登录并获取身份信息")
    @PostMapping("/login")
    @AuthLog(type = AuthLog.AuthType.LOGIN, description = "用户登录系统")
    public Result<UserVO> login(@Valid @RequestBody UserLoginDTO dto, HttpServletRequest request) {
        UserVO user = userService.login(dto);
        attachLoginInfo(user, request);
        return Result.success(user);
    }

    /**
     * 用户登出，清除服务端登录状态。
     * <p>
     * 适用场景：用户在设置页或导航栏点击「退出登录」，前端同时清除本地存储的令牌。
     * 本接口为无状态设计，主要供前端统一调用及记录登出审计日志。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>（可选）由过滤器或服务层使当前令牌失效；</li>
     *   <li>返回空成功响应。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：建议已登录用户调用，但接口本身不做强制校验。
     * 日志：{@link AuthLog}，类型 {@code LOGOUT}，描述「用户退出登录」。
     * </p>
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */
    @Operation(summary = "用户登出，清除服务端登录状态")
    @PostMapping("/logout")
    @AuthLog(type = AuthLog.AuthType.LOGOUT, description = "用户退出登录")
    public Result<Void> logout() {
        return Result.success();
    }

    /**
     * 获取当前登录用户的个人资料。
     * <p>
     * 适用场景：应用初始化时拉取用户信息、个人中心页面展示、判断当前用户角色（普通用户/管理员）。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>从 {@code UserContext} 获取当前登录用户 ID；</li>
     *   <li>查询用户记录并转换为 {@link UserVO}；</li>
     *   <li>返回脱敏后的用户资料。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：已登录用户；未登录时 {@code UserContext} 将抛出未授权异常。
     * 日志：无 {@code @AuthLog} 注解（只读查询）。
     * </p>
     * @return 统一响应 {@link Result}，{@code data} 为 {@link UserVO}，
     *         包含 {@code id}、{@code email}、{@code username}、{@code role} 等基本字段
     */
    @Operation(summary = "获取当前登录用户的个人资料")
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.success(userService.getProfile(UserContext.getUserId()));
    }

    /**
     * 通过邮箱验证码重置用户密码。
     * <p>
     * 适用场景：用户忘记密码，通过「忘记密码」流程输入邮箱、验证码和新密码完成重置。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>校验邮箱验证码有效性与用途匹配（FORGOT_PASSWORD 类型）；</li>
     *   <li>根据邮箱查找用户记录；</li>
     *   <li>新密码加密后更新；</li>
     *   <li>使该用户已有登录凭证失效（由服务层负责）。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：公开接口，无需登录（凭验证码鉴权）。
     * 日志：{@link AuthLog}，类型 {@code FORGOT_PASSWORD}，描述「用户重置密码」；
     *       默认不记录新密码。
     * </p>
     * @param dto 密码重置请求体，经 {@code @Valid} 校验。须包含 {@code email}、
     *            {@code code}（验证码）、{@code newPassword}（新密码）
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */
    @Operation(summary = "通过邮箱验证码重置用户密码")
    @PostMapping("/reset-password")
    @AuthLog(type = AuthLog.AuthType.FORGOT_PASSWORD, description = "用户重置密码")
    public Result<Void> resetPassword(@Valid @RequestBody UserResetPasswordDTO dto) {
        userService.resetPassword(dto);
        return Result.success();
    }

    /**
     * 向指定邮箱发送验证码。
     * <p>
     * 适用场景：注册、忘记密码等流程中，用户请求系统向其邮箱发送一次性验证码。
     * 服务端会记录发送 IP 并实施频率限制（由 {@link VerificationCodeService} 负责）。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>通过 {@link IpLocationService#resolveClientIp(HttpServletRequest)} 解析客户端 IP；</li>
     *   <li>校验邮箱格式与验证码类型合法性；</li>
     *   <li>检查发送频率限制；</li>
     *   <li>生成验证码并通过邮件服务发送。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：公开接口，无需登录。
     * 日志：{@link AuthLog}，类型 {@code SEND_CODE}，描述「发送邮箱验证码」。
     * </p>
     * @param email   目标邮箱地址，查询参数，不可为空，须为合法邮箱格式
     * @param type    验证码用途类型，查询参数，不可为空；
     *                通常为 {@code REGISTER}（注册）或 {@code FORGOT_PASSWORD}（忘记密码）
     * @param request HTTP 请求对象，用于解析客户端 IP 以实施频率限制与审计
     * @return 统一响应 {@link Result}，{@code data} 为 null 的空成功响应
     */
    @Operation(summary = "向指定邮箱发送验证码")
    @PostMapping("/send-code")
    @AuthLog(type = AuthLog.AuthType.SEND_CODE, description = "发送邮箱验证码")
    public Result<Void> sendCode(@Parameter(description = "目标邮箱地址，查询参数，不可为空，须为合法邮箱格式") @RequestParam String email,
                                 @Parameter(description = "验证码用途类型，查询参数，不可为空； 通常为 REGISTER（注册）或 FORGOT_PASSWORD（忘记密码）") @RequestParam String type,
                                 HttpServletRequest request) {
        String ip = ipLocationService.resolveClientIp(request);
        verificationCodeService.sendCode(email, type, ip);
        return Result.success();
    }

    /**
     * 为登录成功的用户附加本次登录的 IP 及地理归属地信息。
     * <p>
     * 适用场景：{@link #login(UserLoginDTO, HttpServletRequest)} 内部调用，
     * 将客户端 IP 归属地写入 {@link UserVO#setLoginInfo(IpLocationVO)}，
     * 供前端在登录后展示「本次登录来自 xx 地区」的安全提示。
     * </p>
     * <p>
     * 处理流程：
     * <ol>
     *   <li>优先从请求属性 {@link RequestConstants#CLIENT_IP} 和
     *       {@link RequestConstants#IP_LOCATION} 读取（由前置过滤器可能已解析）；</li>
     *   <li>若属性为空，则调用 {@link IpLocationService} 实时解析 IP 与归属地；</li>
     *   <li>组装 {@link IpLocationVO} 并设置到用户 VO 的 {@code loginInfo} 字段；
     *       归属地查询失败时 {@code location} 设为「未知归属地」。</li>
     * </ol>
     * </p>
     * <p>
     * 权限要求：内部私有方法，无独立权限校验。
     * 日志：无独立日志注解，登录审计由 {@link #login} 的 {@code @AuthLog} 覆盖。
     * </p>
     * @param user    登录成功后待 enrich 的用户 VO，不可为空；方法将向其写入 {@code loginInfo}
     * @param request 当前 HTTP 请求，用于读取 IP 属性或回退到实时 IP 解析
     */
    private void attachLoginInfo(UserVO user, HttpServletRequest request) {
        String ip = (String) request.getAttribute(RequestConstants.CLIENT_IP);
        IpLocationVO location = (IpLocationVO) request.getAttribute(RequestConstants.IP_LOCATION);

        if (ip == null) {
            ip = ipLocationService.resolveClientIp(request);
        }
        if (location == null) {
            location = ipLocationService.lookup(ip);
        }

        IpLocationVO loginInfo = new IpLocationVO();
        loginInfo.setIp(ip);
        if (location != null) {
            loginInfo.setCountry(location.getCountry());
            loginInfo.setRegion(location.getRegion());
            loginInfo.setCity(location.getCity());
            loginInfo.setIsp(location.getIsp());
            loginInfo.setLocation(location.getLocation());
        } else {
            loginInfo.setLocation("未知归属地");
        }
        user.setLoginInfo(loginInfo);
    }
}
