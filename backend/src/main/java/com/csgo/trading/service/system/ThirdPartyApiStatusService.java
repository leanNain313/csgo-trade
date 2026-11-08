package com.csgo.trading.service.system;

import com.csgo.trading.entity.system.ThirdPartyApiStatus;

/**
 * 第三方接口状态表读写。监控页、直连探活和爬取健康检查都通过本服务回写。
 */
public interface ThirdPartyApiStatusService {

    /**
     * 按编码读取状态。不存在返回 null。
     * @param code 接口编码
     * @return 状态行
     */
    ThirdPartyApiStatus find(String code);

    /**
     * 没有记录时插入 UNKNOWN，已有记录只刷新名称和地址。
     * @param code 编码
     * @param name 名称
     * @param targetUrl 地址
     */
    void ensure(String code, String name, String targetUrl);

    /**
     * 写入一次探活结果。
     * @param code 编码
     * @param name 名称
     * @param targetUrl 实际请求地址
     * @param up 是否可用
     * @param latencyMs 耗时
     * @param message 说明，超长会截断
     */
    void mark(String code, String name, String targetUrl, boolean up, long latencyMs, String message);

    /**
     * 该接口是否允许探活。没有记录或字段为空时视为开启。
     * @param code 接口编码
     * @return true 开启
     */
    boolean isEnabled(String code);

    /**
     * 开启或关闭单个接口的探活。没有记录时先补一条 UNKNOWN。
     * @param code 接口编码
     * @param name 名称
     * @param targetUrl 地址
     * @param enabled true 开启，false 关闭
     */
    void setEnabled(String code, String name, String targetUrl, boolean enabled);
}
