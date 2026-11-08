package com.csgo.trading.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明接口所需 RBAC 权限码。
 * <p>
 * 可标注在控制器类或方法上，方法上的声明会与类上的声明叠加（全部需要满足）。
 * 默认多个权限码满足任意一个即可访问；{@code allOf = true} 时要求全部具备。
 * 由 {@link com.csgo.trading.aspect.PermissionAspect} 统一校验。
 * </p>
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface RequirePermission {

    /**
     * 所需权限码，见 {@link com.csgo.trading.constant.PermissionCodes}。
     * @return 权限码数组
     */
    String[] value();

    /**
     * true 表示必须同时具备 value 中全部权限，false 表示具备任意一个即可。
     * @return 是否要求全部满足
     */
    boolean allOf() default false;
}
