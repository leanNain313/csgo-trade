package com.csgo.trading.aspect;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.csgo.trading.annotation.AuthLog;
import com.csgo.trading.common.Result;
import com.csgo.trading.constant.RequestConstants;
import com.csgo.trading.dto.user.UserResetPasswordDTO;
import com.csgo.trading.entity.system.OperationLogEntity;
import com.csgo.trading.entity.user.User;
import com.csgo.trading.mapper.system.OperationLogMapper;
import com.csgo.trading.mapper.user.UserMapper;
import com.csgo.trading.service.system.IpLocationService;
import com.csgo.trading.util.LogPayloadUtil;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.system.IpLocationVO;
import com.csgo.trading.vo.user.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户认证操作日志切面，专门记录登录、注册、登出等安全敏感操作。
 * 相比通用操作日志，本切面会对密码、Token 等敏感字段进行脱敏处理。
 * 同时将客户端 IP 及归属地写入请求属性，供后续业务层复用，避免重复查询。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuthLogAspect {

    private final OperationLogMapper operationLogMapper;
    private final IpLocationService ipLocationService;
    private final UserMapper userMapper;

    /**
     * 定义认证日志切点，匹配所有标注 {@link AuthLog} 注解的方法。
     * 通常绑定在用户控制器中的登录、注册、找回密码等接口上。
     * 该切点本身不执行业务逻辑，仅作为环绕通知的切入点声明。
     */
    @Pointcut("@annotation(com.csgo.trading.annotation.AuthLog)")
    public void authLogPointcut() {
    }

    /**
     * 环绕通知：记录认证类操作的完整审计日志。
     * 根据 {@link AuthLog} 注解配置决定参数采集策略，默认不记录原始密码等敏感信息。
     * 执行前解析 IP 归属地并写入请求属性；执行后从 {@link UserContext} 或返回值中提取用户信息。
     * 失败时同样持久化日志，便于安全审计与异常登录行为分析。
     * @param point AOP 切点，包含被拦截方法的目标对象、参数及签名信息
     * @return 目标方法的原始返回值
     * @throws Throwable 目标方法抛出的任意异常，原样向上传播
     */
    @Around("authLogPointcut()")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        long startTime = System.currentTimeMillis();

        OperationLogEntity logEntity = new OperationLogEntity();
        String username = null;
        AuthLog authLog = null;
        HttpServletRequest request = null;

        try {
            MethodSignature signature = (MethodSignature) point.getSignature();
            Method method = signature.getMethod();
            authLog = method.getAnnotation(AuthLog.class);

            if (authLog != null) {
                String operation = authLog.type().getDescription();
                if (StrUtil.isNotBlank(authLog.description())) {
                    operation = operation + " - " + authLog.description();
                }
                logEntity.setOperation(operation);

                if (authLog.recordParams()) {
                    Object[] args = point.getArgs();
                    if (args != null && args.length > 0) {
                        logEntity.setParams(LogPayloadUtil.sanitizeText(sanitizeParams(args, authLog.type())));
                    }
                } else if (authLog.type() == AuthLog.AuthType.SEND_CODE) {
                    logEntity.setParams(LogPayloadUtil.sanitizeText(buildSendCodeParams(point.getArgs())));
                } else {
                    username = extractUsername(point.getArgs(), authLog.type());
                    if (StrUtil.isNotBlank(username)) {
                        Map<String, String> paramMap = new HashMap<>();
                        paramMap.put("username", username);
                        logEntity.setParams(LogPayloadUtil.toLogJson(paramMap));
                    }
                }
            }

            String className = point.getTarget().getClass().getName();
            String methodName = signature.getName();
            logEntity.setMethod(className + "." + methodName);

            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                request = attributes.getRequest();
                try {
                    String ip = ipLocationService.resolveClientIp(request);
                    IpLocationVO location = ipLocationService.lookup(ip);
                    logEntity.setIp(ip);
                    applyLocation(logEntity, location);
                    request.setAttribute(RequestConstants.CLIENT_IP, ip);
                    request.setAttribute(RequestConstants.IP_LOCATION, location);
                } catch (Exception ipEx) {
                    log.warn("解析客户端 IP 失败，跳过归属地记录: {}", ipEx.getMessage());
                }
            }

            Object result = point.proceed();

            fillUserInfo(logEntity, username, authLog, point.getArgs(), result);

            if (result != null) {
                logEntity.setResult(LogPayloadUtil.sanitizeText(sanitizeResult(result)));
            }

            logEntity.setStatus("SUCCESS");
            return result;

        } catch (Throwable e) {
            logEntity.setStatus("FAIL");
            logEntity.setErrorMsg(LogPayloadUtil.truncate(e.getMessage()));

            if (StrUtil.isBlank(logEntity.getUsername()) && StrUtil.isNotBlank(username)) {
                logEntity.setUsername(username);
            }
            if (authLog != null && authLog.type() == AuthLog.AuthType.FORGOT_PASSWORD) {
                fillForgotPasswordUser(logEntity, point.getArgs());
            }

            throw e;
        } finally {
            long executionTime = System.currentTimeMillis() - startTime;
            logEntity.setExecutionTime(executionTime);

            try {
                operationLogMapper.insert(logEntity);
            } catch (Exception e) {
                log.error("保存认证操作日志失败", e);
            }
            log.info("认证执行日志 operation={} method={} userId={} username={} status={} costMs={} params={} result={} error={}",
                    logEntity.getOperation(),
                    logEntity.getMethod(),
                    logEntity.getUserId(),
                    logEntity.getUsername(),
                    logEntity.getStatus(),
                    logEntity.getExecutionTime(),
                    logEntity.getParams(),
                    logEntity.getResult(),
                    logEntity.getErrorMsg());
        }
    }

    /**
     * 从多种来源填充日志中的用户标识信息。
     * 优先读取 {@link UserContext} 中 JWT 拦截器已解析的用户 ID 与用户名。
     * 若上下文不可用（如登录前场景），则尝试从 {@link Result} 包装的 {@link UserVO} 中提取。
     * 忘记密码场景还会额外调用 {@link #fillForgotPasswordUser} 通过邮箱反查用户。
     * @param logEntity 待填充的操作日志实体
     * @param username  从请求参数中预先提取的用户名，可为 null
     * @param authLog   认证日志注解实例，用于判断操作类型
     * @param args      目标方法的原始参数数组
     * @param result    目标方法的返回值
     */
    private void fillUserInfo(OperationLogEntity logEntity, String username, AuthLog authLog,
                              Object[] args, Object result) {
        try {
            Long userId = UserContext.getUserId();
            String contextUsername = UserContext.getUsername();
            if (userId != null) {
                logEntity.setUserId(userId);
            }
            if (StrUtil.isNotBlank(contextUsername)) {
                logEntity.setUsername(contextUsername);
            }
        } catch (Exception ignored) {
            // 登录、注册等操作可能还没有用户上下文
        }

        if (result instanceof Result<?> resultObj && resultObj.getData() instanceof UserVO userVO) {
            logEntity.setUserId(userVO.getId());
            logEntity.setUsername(userVO.getUsername());
        }

        if (authLog != null && authLog.type() == AuthLog.AuthType.FORGOT_PASSWORD) {
            fillForgotPasswordUser(logEntity, args);
        }

        if (StrUtil.isBlank(logEntity.getUsername()) && StrUtil.isNotBlank(username)) {
            logEntity.setUsername(username);
        }
    }

    /**
     * 为忘记密码操作补充用户信息，通过邮箱反查数据库中的用户记录。
     * 若邮箱对应用户存在，则写入真实的 userId 与 username；否则仅记录邮箱作为标识。
     * 当日志中已有 userId 时跳过，避免覆盖登录态中更准确的上下文信息。
     * @param logEntity 待填充的操作日志实体
     * @param args      目标方法参数，首个参数应为 {@link UserResetPasswordDTO}
     */
    private void fillForgotPasswordUser(OperationLogEntity logEntity, Object[] args) {
        if (args == null || args.length == 0 || logEntity.getUserId() != null) {
            return;
        }
        Object firstArg = args[0];
        if (!(firstArg instanceof UserResetPasswordDTO dto)) {
            return;
        }
        if (StrUtil.isBlank(dto.getEmail())) {
            return;
        }
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, dto.getEmail()));
        if (user != null) {
            logEntity.setUserId(user.getId());
            logEntity.setUsername(user.getUsername());
        } else {
            logEntity.setUsername(dto.getEmail());
        }
    }

    /**
     * 将 IP 归属地查询结果写入操作日志实体的地理字段。
     * 依次填充国家、省份、城市、运营商及格式化后的完整地址字符串。
     * 当归属地信息为空时直接返回，不修改日志实体已有内容。
     * @param logEntity 待填充的操作日志实体
     * @param location  IP 归属地查询结果，可为 null
     */
    private void applyLocation(OperationLogEntity logEntity, IpLocationVO location) {
        if (location == null) {
            return;
        }
        logEntity.setIpCountry(location.getCountry());
        logEntity.setIpRegion(location.getRegion());
        logEntity.setIpCity(location.getCity());
        logEntity.setIpIsp(location.getIsp());
        logEntity.setIpLocation(location.getLocation());
    }

    /**
     * 构建发送验证码操作的参数 JSON，仅记录邮箱与验证码类型。
     * 不记录验证码本身，避免敏感信息泄露到审计日志中。
     * 参数不足两个时仍返回合法 JSON，缺失字段会被省略。
     * @param args 目标方法参数数组，期望第 0 个为邮箱、第 1 个为验证码类型
     * @return 脱敏后的参数 JSON 字符串
     */
    private String buildSendCodeParams(Object[] args) {
        Map<String, String> paramMap = new HashMap<>();
        if (args != null && args.length >= 2) {
            if (args[0] != null) {
                paramMap.put("email", args[0].toString());
            }
            if (args[1] != null) {
                paramMap.put("type", args[1].toString());
            }
        }
        return JSONUtil.toJsonStr(paramMap);
    }

    /**
     * 从请求 DTO 中反射提取用户名或邮箱，用于未登录场景下的日志标识。
     * 优先调用 {@code getUsername()} 方法，失败时降级尝试 {@code getEmail()}。
     * 适用于登录、注册等操作的参数对象，提取失败时返回 null 且不中断主流程。
     * @param args     目标方法参数数组
     * @param authType 认证操作类型，当前用于区分不同场景的提取策略
     * @return 提取到的用户名或邮箱，无法提取时返回 null
     */
    private String extractUsername(Object[] args, AuthLog.AuthType authType) {
        if (args == null || args.length == 0) {
            return null;
        }

        try {
            Object firstArg = args[0];
            if (firstArg == null) {
                return null;
            }

            try {
                Method getUsernameMethod = firstArg.getClass().getMethod("getUsername");
                Object usernameObj = getUsernameMethod.invoke(firstArg);
                if (usernameObj != null) {
                    return usernameObj.toString();
                }
            } catch (Exception e) {
                try {
                    Method getEmailMethod = firstArg.getClass().getMethod("getEmail");
                    Object emailObj = getEmailMethod.invoke(firstArg);
                    if (emailObj != null) {
                        return emailObj.toString();
                    }
                } catch (Exception ex) {
                    // 忽略
                }
            }
        } catch (Exception e) {
            log.warn("提取用户名失败", e);
        }

        return null;
    }

    /**
     * 对认证请求参数进行脱敏处理，仅保留用户名/邮箱并将密码替换为占位符。
     * 通过反射读取 DTO 的 getter 方法，避免将整个对象序列化导致密码泄露。
     * 序列化结果超过 2000 字符时截断，防止单条日志占用过多存储空间。
     * @param args     目标方法参数数组
     * @param authType 认证操作类型，可用于后续扩展不同脱敏策略
     * @return 脱敏后的参数 JSON 字符串，处理失败时返回固定错误提示
     */
    private String sanitizeParams(Object[] args, AuthLog.AuthType authType) {
        if (args == null || args.length == 0) {
            return null;
        }

        try {
            Map<String, Object> sanitizedMap = new HashMap<>();
            Object firstArg = args[0];

            if (firstArg != null) {
                try {
                    Method getUsernameMethod = firstArg.getClass().getMethod("getUsername");
                    Object username = getUsernameMethod.invoke(firstArg);
                    if (username != null) {
                        sanitizedMap.put("username", username);
                    }
                } catch (Exception e) {
                    // 忽略
                }

                try {
                    Method getEmailMethod = firstArg.getClass().getMethod("getEmail");
                    Object email = getEmailMethod.invoke(firstArg);
                    if (email != null) {
                        sanitizedMap.put("email", email);
                    }
                } catch (Exception e) {
                    // 忽略
                }

                sanitizedMap.put("password", "***");
            }

            String result = JSONUtil.toJsonStr(sanitizedMap);
            return LogPayloadUtil.truncate(result);
        } catch (Exception e) {
            log.warn("参数脱敏处理失败", e);
            return "参数脱敏处理失败";
        }
    }

    /**
     * 对认证操作的返回结果进行脱敏，隐藏 JWT Token 与密码等敏感字段。
     */
    private String sanitizeResult(Object result) {
        try {
            return LogPayloadUtil.toLogJson(result);
        } catch (Exception e) {
            return "结果脱敏处理失败";
        }
    }
}
