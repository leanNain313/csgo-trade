package com.csgo.trading.aspect;

import cn.hutool.core.util.StrUtil;
import com.csgo.trading.annotation.OperationLog;
import com.csgo.trading.entity.system.OperationLogEntity;
import com.csgo.trading.mapper.system.OperationLogMapper;
import com.csgo.trading.service.system.IpLocationService;
import com.csgo.trading.util.LogPayloadUtil;
import com.csgo.trading.util.UserContext;
import com.csgo.trading.vo.system.IpLocationVO;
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

/**
 * 业务操作日志切面，拦截标注 {@link OperationLog} 的控制器或服务方法。
 * 采集操作描述、请求参数、返回结果、耗时及客户端 IP，入库并输出详细控制台日志。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private final OperationLogMapper operationLogMapper;
    private final IpLocationService ipLocationService;

    @Pointcut("@annotation(com.csgo.trading.annotation.OperationLog)")
    public void operationLogPointcut() {
    }

    /**
     * 环绕通知：完整记录业务操作的请求参数与响应结果。
     */
    @Around("operationLogPointcut()")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        long startTime = System.currentTimeMillis();
        OperationLogEntity logEntity = new OperationLogEntity();

        try {
            MethodSignature signature = (MethodSignature) point.getSignature();
            Method method = signature.getMethod();
            OperationLog operationLog = method.getAnnotation(OperationLog.class);

            if (operationLog != null) {
                String operation = operationLog.value();
                if (StrUtil.isBlank(operation)) {
                    operation = operationLog.description();
                }
                logEntity.setOperation(operation);
            }

            String className = point.getTarget().getClass().getName();
            String methodName = signature.getName();
            logEntity.setMethod(className + "." + methodName);
            logEntity.setParams(LogPayloadUtil.toLogJson(point.getArgs()));

            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String ip = ipLocationService.resolveClientIp(request);
                IpLocationVO location = ipLocationService.lookup(ip);
                logEntity.setIp(ip);
                applyLocation(logEntity, location);
            }

            Object result = point.proceed();

            Long userId = UserContext.getUserId();
            String username = UserContext.getUsername();
            if (userId != null) {
                logEntity.setUserId(userId);
            }
            if (StrUtil.isNotBlank(username)) {
                logEntity.setUsername(username);
            }
            logEntity.setResult(LogPayloadUtil.toLogJson(result));
            logEntity.setStatus("SUCCESS");
            return result;
        } catch (Throwable e) {
            logEntity.setStatus("FAIL");
            logEntity.setErrorMsg(LogPayloadUtil.truncate(e.getMessage()));
            throw e;
        } finally {
            long executionTime = System.currentTimeMillis() - startTime;
            logEntity.setExecutionTime(executionTime);
            try {
                operationLogMapper.insert(logEntity);
            } catch (Exception e) {
                log.error("保存操作日志失败", e);
            }
            log.info("业务执行日志 operation={} method={} userId={} username={} status={} costMs={} params={} result={} error={}",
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
}
