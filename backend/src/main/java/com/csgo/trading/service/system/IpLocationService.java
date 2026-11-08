package com.csgo.trading.service.system;

import com.csgo.trading.vo.system.IpLocationVO;
import jakarta.servlet.http.HttpServletRequest;

/**
 * IP 归属地查询服务接口，用于解析客户端真实 IP 并查询其地理归属。
 * 支撑操作日志审计、验证码 IP 限流等安全场景；优先使用 pconline，失败时降级 ip-api。
 */
public interface IpLocationService {

    /**
     * 查询指定 IP 的归属地信息，用于操作日志展示或安全审计。
     * 内网 IP 直接返回「内网地址」；公网 IP 依次尝试 pconline 与 ip-api，成功结果写入进程内缓存。
     * @param ip 待查询的 IPv4/IPv6 地址字符串
     * @return 归属地视图，包含国家、省份、城市、运营商及拼接后的展示文本
     */
    IpLocationVO lookup(String ip);

    /**
     * 从 HTTP 请求中解析客户端真实公网 IP，用于验证码限流与日志记录。
     * 优先读取 X-Forwarded-For 等代理头；若得到内网 IP 则通过 ip-api 公网接口兜底获取出口 IP。
     * @param request 当前 HTTP 请求对象
     * @return 可解析的公网 IP；无法获取公网 IP 时返回原始解析结果（可能为内网地址）
     */
    String resolveClientIp(HttpServletRequest request);
}
