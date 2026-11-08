package com.csgo.trading.security;

import com.csgo.trading.common.Result;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 开放接口响应通知。只读取统一响应里的 code 和 message，供调用日志判断业务成败。
 * <p>
 * 拦截器拿不到控制器返回值。这里在写出 JSON 之前把这两个字段放到请求上下文，不保存 data。
 * </p>
 */
@ControllerAdvice
public class OpenApiCallOutcomeAdvice implements ResponseBodyAdvice<Object> {
    /**
     * 只有开放拦截器挂过上下文的请求才需要看响应。
     * @param returnType 控制器返回类型
     * @param converterType 将要使用的消息转换器
     * @return 需要处理时返回 true
     */
    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return currentState() != null;
    }

    /**
     * 记录业务 code 和 message，原样返回响应体。
     * @param body 控制器或全局异常处理返回的对象
     * @param returnType 控制器返回类型
     * @param selectedContentType 选中的响应类型
     * @param selectedConverterType 选中的消息转换器
     * @param request 当前请求
     * @param response 当前响应
     * @return 原始响应体
     */
    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (body instanceof Result<?> result) {
            OpenApiCallState state = currentState();
            if (state != null) {
                state.setBusinessCode(result.getCode());
                state.setBusinessMessage(result.getMessage());
                state.setBusinessSeen(true);
            }
        }
        return body;
    }

    /**
     * 从当前线程取出开放调用上下文。
     * @return 没有开放调用上下文时返回 null
     */
    private OpenApiCallState currentState() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return null;
        }
        Object raw = servletAttributes.getRequest().getAttribute(OpenApiAuthInterceptor.CALL_STATE);
        if (raw instanceof OpenApiCallState state) {
            return state;
        }
        return null;
    }
}
