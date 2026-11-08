package com.csgo.trading.common;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 统一 API 响应结果封装类。
 * 所有控制器接口均返回此结构，包含 code（状态码）、message（提示信息）和 data（业务数据）三个字段。
 * 成功时 code=200，失败时 code=500，与前端约定的 JSON 契约保持一致。
 * @param <T> 业务数据的类型，无数据时为 Void 或 null
 */
@Data
@Schema(description = "统一 API 响应结果封装类")
public class Result<T> {
    /** HTTP 语义状态码，200 表示成功，500 表示业务或系统错误 */
    @Schema(description = "HTTP 语义状态码，200 表示成功，500 表示业务或系统错误")
    private Integer code;
    /** 面向用户的提示信息，成功时为 "success"，失败时为具体错误描述 */
    @Schema(description = "面向用户的提示信息，成功时为 \"success\"，失败时为具体错误描述")
    private String message;
    /** 业务数据载荷，失败时通常为 null */
    @Schema(description = "业务数据载荷，失败时通常为 null")
    private T data;
    /**
     * 构建携带业务数据的成功响应。
     * 固定设置 code=200、message="success"，并将 data 设为目标对象。
     * 适用于查询、创建等需要返回结果实体的接口。
     * @param data 业务数据，可为 null
     * @param <T>  数据类型
     * @return code=200 的成功 Result
     */
    public static <T> Result<T> success(T data) {
        Result<T> result = new Result<>();
        result.setCode(200);
        result.setMessage("success");
        result.setData(data);
        return result;
    }

    /**
     * 构建无业务数据的成功响应。
     * 适用于删除、更新等仅需确认操作成功的接口。
     * 内部委托 {@link #success(Object)} 并传入 null 作为 data。
     * @param <T> 数据类型
     * @return code=200、data=null 的成功 Result
     */
    public static <T> Result<T> success() {
        return success(null);
    }

    /**
     * 构建失败响应，携带自定义错误信息。
     * 固定设置 code=500，data 为 null。
     * 由 {@link com.csgo.trading.config.GlobalExceptionHandler} 及业务层主动返回错误时使用。
     * @param message 面向用户的错误描述
     * @param <T>     数据类型
     * @return code=500 的失败 Result
     */
    public static <T> Result<T> error(String message) {
        Result<T> result = new Result<>();
        result.setCode(500);
        result.setMessage(message);
        return result;
    }
}
