package com.csgo.trading.client.common;

import lombok.Getter;

/** 外部大盘接口请求或业务响应失败。 */
@Getter
public class BroadMarketClientException extends RuntimeException {
    private final Integer httpStatus;
    private final String errorCode;
    private final String responseBody;

    public BroadMarketClientException(String message, Integer httpStatus, String errorCode,
                                      String responseBody, Throwable cause) {
        super(message, cause);
        this.httpStatus = httpStatus;
        this.errorCode = errorCode;
        this.responseBody = responseBody;
    }

    public BroadMarketClientException(String message, Integer httpStatus, String errorCode,
                                      String responseBody) {
        this(message, httpStatus, errorCode, responseBody, null);
    }
}
