package com.csgo.trading.annotation;

import java.lang.annotation.*;

/**
 * 业务操作日志注解。
 * 标注在需要记录审计日志的控制器或服务方法上，由 {@link com.csgo.trading.aspect.OperationLogAspect} 自动拦截。
 * 支持通过 value 或 description 指定操作描述，未填写时以方法签名作为标识。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperationLog {
    /**
     * 操作类型或简短名称，优先作为日志 operation 字段的值。
     * 与 description 二选一填写即可；value 为空时会降级使用 description。
     * @return 操作类型标识，默认为空字符串
     */
    String value() default "";

    /**
     * 操作的详细描述，当 value 为空时作为 operation 字段的备选值。
     * 建议使用中文描述具体操作，如「新增交易记录」「导出盈亏报表」。
     * @return 操作描述文字，默认为空字符串
     */
    String description() default "";
}
