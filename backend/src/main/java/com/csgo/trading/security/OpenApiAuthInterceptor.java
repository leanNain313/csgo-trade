package com.csgo.trading.security;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.csgo.trading.config.properties.OpenApiProperties;
import com.csgo.trading.entity.openapi.OpenApiCallLog;
import com.csgo.trading.entity.openapi.OpenApiEndpoint;
import com.csgo.trading.entity.openapi.OpenApiToken;
import com.csgo.trading.service.member.MemberPlanService;
import com.csgo.trading.service.member.MemberQuotaService;
import com.csgo.trading.service.openapi.OpenApiCallLogService;
import com.csgo.trading.service.openapi.OpenApiEndpointService;
import com.csgo.trading.service.openapi.OpenApiIpWhitelistService;
import com.csgo.trading.service.openapi.OpenApiTokenService;
import com.csgo.trading.util.OpenApiIpResolver;
import com.csgo.trading.util.OpenApiPath;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 开放接口鉴权拦截器，只处理 {@code /api/open/}。
 * <p>
 * 顺序为：按唯一路径识别接口，校验令牌与启用状态，按令牌决定是否校验 IP 白名单，
 * 拒绝已关闭接口，再按该接口的每分钟额度消耗令牌桶，然后才进入控制器。
 * 成功和失败都写调用日志，日志里没有响应体。日志写入失败不影响已经返回给调用方的结果。
 * 业务成败由 {@link OpenApiCallOutcomeAdvice} 从 Result 的 code、message 补齐，不读取 data。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OpenApiAuthInterceptor implements HandlerInterceptor {
    /** 请求属性名，响应通知和收尾写日志都读它 */
    public static final String CALL_STATE = "openApiCallState";
    private static final String API_UNKNOWN = "未知开放接口";
    private final OpenApiProperties properties;
    private final OpenApiTokenService openApiTokenService;
    private final OpenApiIpWhitelistService openApiIpWhitelistService;
    private final OpenApiEndpointService openApiEndpointService;
    private final OpenApiRateLimiter openApiRateLimiter;
    private final OpenApiCallLogService openApiCallLogService;
    private final MemberPlanService memberPlanService;
    private final MemberQuotaService memberQuotaService;
    private final ObjectMapper objectMapper;

    /**
     * 完成接口识别、鉴权、白名单、关闭判断和限流。拒绝时立刻记日志并返回 false，因为失败时不会进入 {@link #afterCompletion}。
     * @param request 当前请求
     * @param response 当前响应
     * @param handler 目标处理器
     * @return false 表示已拒绝
     * @throws Exception 写出拒绝响应失败时
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (!AuthPaths.isOpenApi(AuthPaths.withinApplication(request))) {
            return true;
        }
        OpenApiCallState state = begin(request);
        try {
            OpenApiEndpoint endpoint = openApiEndpointService.findByPath(state.getRoute());
            if (endpoint == null) {
                reject(state, response, 404, "未知开放接口");
                return false;
            }
            state.setApiName(endpoint.getName());
            String plain = request.getHeader(properties.getHeaderName());
            if (StrUtil.isBlank(plain)) {
                reject(state, response, 401, "缺少开放平台令牌");
                return false;
            }
            OpenApiToken token = openApiTokenService.findByPlainToken(plain.trim());
            if (token == null || !OpenApiToken.ENABLED.equals(token.getStatus())) {
                reject(state, response, 401, "令牌无效或已停用");
                return false;
            }
            state.setTokenId(token.getId());
            state.setTokenName(token.getName());
            if (!OpenApiToken.ALLOW_ALL_IP.equals(token.getAllowAllIp())
                    && !openApiIpWhitelistService.matches(token.getId(), state.getIp())) {
                reject(state, response, 403, "IP 不在该令牌白名单");
                return false;
            }
            if (!OpenApiEndpoint.OPEN.equals(endpoint.getStatus())) {
                reject(state, response, 403, "接口已关闭");
                return false;
            }
            int permits = endpoint.getRateLimitPerMinute() == null
                    ? properties.getRateLimitPerMinute()
                    : endpoint.getRateLimitPerMinute();
            if (token.getUserId() != null) {
                try {
                    permits = memberQuotaService.effectiveApiRateLimit(token.getUserId(), permits);
                } catch (RuntimeException ex) {
                    reject(state, response, 403, ex.getMessage());
                    return false;
                }
            }
            if (!openApiRateLimiter.tryConsume(token.getId(), endpoint.getPath(), permits)) {
                reject(state, response, 429, "调用过于频繁，请稍后再试");
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("开放接口处理失败 route={}", state.getRoute(), e);
            if (!state.isLogged() && !response.isCommitted()) {
                reject(state, response, 500, "系统异常");
            } else if (!state.isLogged()) {
                state.setHttpStatus(500);
                state.setCallStatus(OpenApiCallLog.FAIL);
                state.setErrorMsg("系统异常");
                writeLog(state);
            }
            return false;
        }
    }

    /**
     * 控制器返回后补齐业务成败并写日志。鉴权拒绝已在 {@link #preHandle} 记过，这里不再写第二次。
     * @param request 当前请求
     * @param response 当前响应
     * @param handler 目标处理器
     * @param ex 未被处理的异常
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        Object raw = request.getAttribute(CALL_STATE);
        if (!(raw instanceof OpenApiCallState state) || state.isLogged()) {
            return;
        }
        try {
            fillOutcome(state, response, ex);
            writeLog(state);
        } catch (Exception e) {
            log.error("记录开放接口调用日志失败 route={}", state.getRoute(), e);
        }
    }

    /**
     * 记下请求元数据。路径收成接口表使用的唯一路径。参数只含查询串，不读请求头，避免把令牌写进日志。
     * @param request 当前请求
     * @return 挂到请求上的上下文
     */
    private OpenApiCallState begin(HttpServletRequest request) {
        OpenApiCallState state = new OpenApiCallState();
        state.setRequestTime(LocalDateTime.now());
        state.setStartedAt(System.nanoTime());
        state.setIp(OpenApiIpResolver.resolve(request));
        state.setRoute(OpenApiPath.normalize(AuthPaths.withinApplication(request)));
        state.setApiName(API_UNKNOWN);
        state.setParams(queryParams(request));
        state.setCallStatus(OpenApiCallLog.SUCCESS);
        request.setAttribute(CALL_STATE, state);
        return state;
    }

    /**
     * 写出拒绝响应并记一条失败日志。
     * @param state 当前调用上下文
     * @param response 当前响应
     * @param status HTTP 状态
     * @param message 面向调用方的原因
     * @throws IOException 写出失败时
     */
    private void reject(OpenApiCallState state, HttpServletResponse response, int status, String message) throws IOException {
        state.setHttpStatus(status);
        state.setCallStatus(OpenApiCallLog.FAIL);
        state.setErrorMsg(message);
        writeDeny(response, status, message);
        writeLog(state);
    }

    /**
     * 用业务 code 和 HTTP 状态决定日志成败。没有 Result 时只看 HTTP 状态。
     * @param state 当前调用上下文
     * @param response 当前响应
     * @param ex 未被处理的异常
     */
    private void fillOutcome(OpenApiCallState state, HttpServletResponse response, Exception ex) {
        int httpStatus = response.getStatus();
        if (httpStatus <= 0) {
            httpStatus = 200;
        }
        if (state.isBusinessSeen()) {
            Integer code = state.getBusinessCode();
            state.setHttpStatus(httpStatus);
            if (httpStatus >= 400 || (code != null && code != 200)) {
                state.setCallStatus(OpenApiCallLog.FAIL);
                String fallback = httpStatus >= 400 ? "调用失败" : "业务处理失败";
                state.setErrorMsg(StrUtil.blankToDefault(state.getBusinessMessage(), fallback));
                return;
            }
            state.setCallStatus(OpenApiCallLog.SUCCESS);
            state.setErrorMsg(null);
            return;
        }
        if (ex != null || httpStatus >= 400) {
            state.setHttpStatus(httpStatus >= 400 ? httpStatus : 500);
            state.setCallStatus(OpenApiCallLog.FAIL);
            state.setErrorMsg(httpStatus >= 400 ? "调用失败" : "系统异常");
            return;
        }
        state.setHttpStatus(httpStatus);
        state.setCallStatus(OpenApiCallLog.SUCCESS);
        state.setErrorMsg(null);
    }

    /**
     * 组装日志行并交给服务入库。服务内部会截断字段并吞掉插入异常。
     * @param state 当前调用上下文
     */
    private void writeLog(OpenApiCallState state) {
        if (state.isLogged()) {
            return;
        }
        state.setLogged(true);
        OpenApiCallLog row = new OpenApiCallLog();
        row.setTokenId(state.getTokenId());
        row.setTokenName(state.getTokenName());
        row.setIp(state.getIp());
        row.setApiName(StrUtil.blankToDefault(state.getApiName(), API_UNKNOWN));
        row.setRoute(state.getRoute());
        row.setParams(state.getParams());
        row.setHttpStatus(state.getHttpStatus());
        row.setStatus(state.getCallStatus());
        row.setErrorMsg(state.getErrorMsg());
        row.setCostMs(Math.max(0L, (System.nanoTime() - state.getStartedAt()) / 1_000_000L));
        row.setCreateTime(state.getRequestTime());
        openApiCallLogService.record(row);
    }

    /**
     * 把查询参数收成 JSON。
     * @param request 当前请求
     * @return 参数 JSON
     */
    private String queryParams(HttpServletRequest request) {
        JSONObject json = new JSONObject(true);
        Map<String, String[]> map = request.getParameterMap();
        if (map == null || map.isEmpty()) {
            return json.toString();
        }
        for (Map.Entry<String, String[]> entry : map.entrySet()) {
            String[] values = entry.getValue();
            if (values == null || values.length == 0) {
                json.set(entry.getKey(), "");
            } else if (values.length == 1) {
                json.set(entry.getKey(), values[0]);
            } else {
                json.set(entry.getKey(), values);
            }
        }
        return json.toString();
    }

    /**
     * 鉴权、关闭、白名单和限流的拒绝响应。结构与安全配置里的 401/403 一致。
     * @param response 当前响应
     * @param status HTTP 状态
     * @param message 面向调用方的原因
     * @throws IOException 写出失败时
     */
    private void writeDeny(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", status);
        body.put("message", message);
        body.put("data", null);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
