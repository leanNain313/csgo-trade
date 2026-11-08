package com.csgo.trading.constant;

/**
 * HTTP 请求上下文属性键常量定义。
 * 用于在 {@link jakarta.servlet.http.HttpServletRequest#setAttribute} 中传递跨层共享的数据。
 * 主要由 {@link com.csgo.trading.aspect.AuthLogAspect} 写入，供后续业务层读取客户端 IP 及归属地。
 */
public final class RequestConstants {

    /** 请求属性键：已解析的客户端真实 IP 地址 */
    public static final String CLIENT_IP = "clientIp";
    /** 请求属性键：IP 归属地查询结果（IpLocationVO 对象） */
    public static final String IP_LOCATION = "ipLocation";
    /**
     * 私有构造方法，禁止实例化常量类。
     * 所有常量均通过类名直接静态引用。
     */
    private RequestConstants() {
    }
}
