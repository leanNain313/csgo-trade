package com.csgo.trading.config;

import com.csgo.trading.common.Result;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理器，统一捕获控制器层抛出的异常并转换为 {@link Result} JSON 响应。
 * 避免未处理异常直接返回 Spring 默认的 500 HTML 错误页，保证前后端 API 契约一致。
 * 覆盖参数校验失败、业务运行时异常及未知系统异常三类场景。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理 Spring MVC 参数绑定与校验失败异常（{@link BindException}）。
     * 从 BindingResult 中提取第一个字段的 defaultMessage 作为用户可读的错误提示。
     * 常见于 {@code @Valid} 注解触发的 DTO 字段校验不通过场景，如必填项为空、格式错误等。
     * @param e 参数绑定异常，包含各字段的校验错误详情
     * @return code=500 的失败 Result，message 为首个字段校验错误信息
     */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException e) {
        String message = e.getBindingResult().getFieldError().getDefaultMessage();
        return Result.error(message);
    }

    /**
     * 处理业务层主动抛出的 {@link RuntimeException}。
     * 将异常 message 直接返回给前端，适用于「用户名已存在」「余额不足」等可预期的业务错误。
     * 不对 message 做额外包装，保持 Service 层抛出的原始提示语义。
     * @param e 运行时异常，message 即为面向用户的错误描述
     * @return code=500 的失败 Result，message 为异常信息
     */
    @ExceptionHandler(RuntimeException.class)
    public Result<Void> handleRuntimeException(RuntimeException e) {
        return Result.error(e.getMessage());
    }

    /**
     * 兜底处理所有未被上述 handler 捕获的 {@link Exception}。
     * 打印完整堆栈到控制台便于运维排查，但对外仅返回通用的「系统异常」提示。
     * 避免将内部实现细节（如 SQL 语句、类名）泄露给前端用户。
     * @param e 未分类的异常
     * @return code=500 的失败 Result，message 固定为「系统异常」
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        e.printStackTrace();
        return Result.error("系统异常");
    }
}
