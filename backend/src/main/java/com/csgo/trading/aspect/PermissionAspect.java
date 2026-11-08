package com.csgo.trading.aspect;

import cn.hutool.core.util.ArrayUtil;
import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.util.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Arrays;

/**
 * RBAC 权限切面，校验 {@link RequirePermission} 声明的权限码。
 * <p>
 * 权限码来自 {@link UserContext#getPermissions()}，由登录拦截器在请求进入时按 user_role
 * 关联表加载。方法和类上的声明都会校验；管理员角色直接放行，避免误配置导致后台不可用。
 * 校验失败抛出运行时异常，由全局异常处理器转换为统一的失败响应。
 * </p>
 */
@Slf4j
@Aspect
@Component
public class PermissionAspect {

    /**
     * 拦截标注 {@link RequirePermission} 的方法或类。
     * @param point 目标方法
     * @return 原方法返回值
     * @throws Throwable 原方法抛出的异常或权限校验失败异常
     */
    @Around("@annotation(com.csgo.trading.annotation.RequirePermission)"
            + " || @within(com.csgo.trading.annotation.RequirePermission)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        Class<?> targetClass = AopUtils.getTargetClass(point.getTarget());
        Method method = AopUtils.getMostSpecificMethod(
                ((MethodSignature) point.getSignature()).getMethod(), targetClass);
        verify(AnnotatedElementUtils.findMergedAnnotation(targetClass, RequirePermission.class));
        verify(AnnotatedElementUtils.findMergedAnnotation(method, RequirePermission.class));
        return point.proceed();
    }

    /**
     * 校验单个声明。空声明直接通过。
     * @param annotation 权限声明
     */
    private void verify(RequirePermission annotation) {
        if (annotation == null) {
            return;
        }
        if (UserContext.isAdmin()) {
            return;
        }
        if (UserContext.getUserId() == null) {
            throw new RuntimeException("请先登录");
        }
        String[] required = annotation.value();
        if (ArrayUtil.isEmpty(required)) {
            return;
        }
        boolean passed = annotation.allOf()
                ? Arrays.stream(required).allMatch(UserContext::hasPermission)
                : Arrays.stream(required).anyMatch(UserContext::hasPermission);
        if (!passed) {
            log.debug("权限校验失败 userId={} required={}", UserContext.getUserId(), Arrays.toString(required));
            throw new RuntimeException("无权限访问该功能");
        }
    }
}
