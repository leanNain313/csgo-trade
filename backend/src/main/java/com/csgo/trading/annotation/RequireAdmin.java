package com.csgo.trading.annotation;

import java.lang.annotation.*;

/**
 * @deprecated 已迁移至 Spring Security {@code @PreAuthorize("hasRole('ADMIN')")}，请勿再使用。
 */
@Deprecated
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireAdmin {
}
