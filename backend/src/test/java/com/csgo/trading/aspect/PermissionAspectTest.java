package com.csgo.trading.aspect;

import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.util.UserContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PermissionAspectTest {

    private final PermissionAspect aspect = new PermissionAspect();

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void rejectsUserWithoutPermission() throws Throwable {
        UserContext.setUserId(7L);
        UserContext.setRole("USER");
        UserContext.setPermissions(List.of("member:self"));

        RuntimeException ex = assertThrows(RuntimeException.class, () -> aspect.around(point("manage")));
        assertEquals("无权限访问该功能", ex.getMessage());
    }

    @Test
    void passesWhenPermissionGranted() throws Throwable {
        UserContext.setUserId(7L);
        UserContext.setRole("USER");
        UserContext.setPermissions(List.of("system:role:manage"));

        assertEquals("ok", aspect.around(point("manage")));
    }

    @Test
    void adminAlwaysPasses() throws Throwable {
        UserContext.setUserId(1L);
        UserContext.setRole("ADMIN");
        UserContext.setPermissions(List.of());

        assertEquals("ok", aspect.around(point("manage")));
    }

    @Test
    void anonymousIsRejected() {
        RuntimeException ex = assertThrows(RuntimeException.class, () -> aspect.around(point("manage")));
        assertEquals("请先登录", ex.getMessage());
    }

    private ProceedingJoinPoint point(String methodName) throws Throwable {
        Method method = Target.class.getDeclaredMethod(methodName);
        MethodSignature signature = mock(MethodSignature.class);
        when(signature.getMethod()).thenReturn(method);
        ProceedingJoinPoint point = mock(ProceedingJoinPoint.class);
        when(point.getSignature()).thenReturn(signature);
        when(point.getTarget()).thenReturn(new Target());
        when(point.proceed()).thenReturn("ok");
        return point;
    }

    /**
     * 测试用的目标类，方法上声明权限码。
     */
    static class Target {
        @RequirePermission("system:role:manage")
        public String manage() {
            return "ok";
        }
    }
}
