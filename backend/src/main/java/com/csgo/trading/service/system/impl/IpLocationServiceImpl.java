package com.csgo.trading.service.system.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.csgo.trading.config.properties.IpLocationProperties;
import com.csgo.trading.service.system.IpLocationService;
import com.csgo.trading.util.IpUtils;
import com.csgo.trading.vo.system.IpLocationVO;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IP 归属地查询实现，用于操作日志与验证码场景的客户端地理信息展示。
 * 公网 IP 优先 pconline（GBK），失败降级 ip-api；成功结果写入进程内 ConcurrentHashMap，无 Redis 副作用。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IpLocationServiceImpl implements IpLocationService {

    private static final String INTERNAL_LOCATION = "内网地址";
    private static final String UNKNOWN_LOCATION = "未知归属地";

    private final IpLocationProperties properties;
    private final ConcurrentHashMap<String, IpLocationVO> cache = new ConcurrentHashMap<>();

    /**
     * 从请求头解析客户端 IP；内网 IP 时尝试 ip-api 公网接口兜底获取出口 IP。
     * @param request HTTP 请求
     * @return 公网 IP 或原始解析结果
     */
    @Override
    public String resolveClientIp(HttpServletRequest request) {
        String ip = IpUtils.getClientIp(request);
        if (isResolvablePublicIp(ip)) {
            return ip;
        }
        IpLocationVO fallback = lookupPublicIpViaIpApi();
        if (fallback != null && StrUtil.isNotBlank(fallback.getIp()) && isResolvablePublicIp(fallback.getIp())) {
            return fallback.getIp();
        }
        return ip;
    }

    /**
     * 查询 IP 归属地：内网直接返回；公网先查内存缓存，再 pconline → ip-api 链式查询。
     * @param ip IP 地址
     * @return 归属地 VO
     */
    @Override
    public IpLocationVO lookup(String ip) {
        ip = StrUtil.blankToDefault(ip, UNKNOWN_LOCATION);
        if (!IpUtils.isValidIp(ip)) {
            return buildUnknown(ip);
        }

        IpLocationVO cached = cache.get(ip);
        if (cached != null) {
            return copyOf(cached);
        }

        if (IpUtils.isInternalIp(ip)) {
            return buildInternal(ip);
        }

        IpLocationVO result = lookupPconline(ip);
        if (result == null) {
            result = lookupIpApi(ip);
        }
        if (result != null && !isUnknown(result)) {
            cache.put(ip, copyOf(result));
            return result;
        }
        return buildUnknown(ip);
    }

    /**
     * 调用 pconline ipJson.jsp 查询国内 IP 归属（响应 GBK 编码）。
     * @param ip 公网 IP
     * @return 归属地 VO；未启用或失败返回 null
     */
    IpLocationVO lookupPconline(String ip) {
        IpLocationProperties.Pconline config = properties.getPconline();
        if (!config.isEnabled()) {
            return null;
        }

        try {
            String url = config.getBaseUrl() + "/ipJson.jsp?ip=" + ip + "&json=true";
            HttpResponse response = HttpRequest.get(url)
                    .timeout(config.getTimeoutMs())
                    .header("User-Agent", config.getUserAgent())
                    .execute();
            if (!response.isOk()) {
                log.warn("pconline 查询失败: ip={}, status={}", ip, response.getStatus());
                return null;
            }

            String body = new String(response.bodyBytes(), Charset.forName("GBK"));
            if (StrUtil.isBlank(body)) {
                return null;
            }

            JSONObject json = JSONUtil.parseObj(body);
            String pro = json.getStr("pro");
            String city = json.getStr("city");
            String addr = json.getStr("addr");
            String operator = json.getStr("operator");

            if (StrUtil.isAllBlank(pro, city, addr)) {
                return null;
            }

            IpLocationVO vo = new IpLocationVO();
            vo.setIp(StrUtil.blankToDefault(json.getStr("ip"), ip));
            vo.setCountry("中国");
            vo.setRegion(pro);
            vo.setCity(city);
            vo.setIsp(operator);
            vo.setLocation(buildDisplay(addr, "中国", pro, city, operator));
            return vo;
        } catch (Exception e) {
            log.warn("pconline 查询异常: ip={}", ip, e);
            return null;
        }
    }

    /**
     * 调用 ip-api.com 查询指定 IP 归属（lang=zh-CN）。
     * @param ip 公网 IP
     * @return 归属地 VO；未启用或失败返回 null
     */
    IpLocationVO lookupIpApi(String ip) {
        IpLocationProperties.IpApi config = properties.getIpApi();
        if (!config.isEnabled()) {
            return null;
        }

        try {
            String url = config.getBaseUrl()
                    + "/json/" + ip
                    + "?lang=zh-CN&fields=status,message,country,regionName,city,isp,query";
            String body = HttpRequest.get(url)
                    .timeout(config.getTimeoutMs())
                    .execute()
                    .body();
            return parseIpApiResponse(body, ip);
        } catch (Exception e) {
            log.warn("ip-api 查询异常: ip={}", ip, e);
            return null;
        }
    }

    /**
     * 调用 ip-api 无 IP 参数接口获取当前出口公网 IP 及归属，用于内网环境兜底。
     * @return 归属地 VO 或 null
     */
    private IpLocationVO lookupPublicIpViaIpApi() {
        IpLocationProperties.IpApi config = properties.getIpApi();
        if (!config.isEnabled()) {
            return null;
        }

        try {
            String url = config.getBaseUrl()
                    + "/json/?lang=zh-CN&fields=status,message,country,regionName,city,isp,query";
            String body = HttpRequest.get(url)
                    .timeout(config.getTimeoutMs())
                    .execute()
                    .body();
            return parseIpApiResponse(body, null);
        } catch (Exception e) {
            log.warn("ip-api 公网 IP 兜底查询异常", e);
            return null;
        }
    }

    /**
     * 解析 ip-api JSON 响应，处理 private/reserved range 与 success 状态。
     * @param body 响应正文
     * @param defaultIp 默认 IP（指定查询时使用）
     * @return 归属地 VO 或 null
     */
    private IpLocationVO parseIpApiResponse(String body, String defaultIp) {
        if (StrUtil.isBlank(body)) {
            return null;
        }

        JSONObject json = JSONUtil.parseObj(body);
        String message = json.getStr("message");
        if ("private range".equalsIgnoreCase(message) || "reserved range".equalsIgnoreCase(message)) {
            return buildInternal(StrUtil.blankToDefault(defaultIp, json.getStr("query")));
        }
        if (!"success".equalsIgnoreCase(json.getStr("status"))) {
            log.warn("ip-api 查询失败: ip={}, message={}", defaultIp, message);
            return null;
        }

        IpLocationVO vo = new IpLocationVO();
        vo.setIp(StrUtil.blankToDefault(json.getStr("query"), defaultIp));
        vo.setCountry(json.getStr("country"));
        vo.setRegion(json.getStr("regionName"));
        vo.setCity(json.getStr("city"));
        vo.setIsp(json.getStr("isp"));
        vo.setLocation(buildDisplay(null, vo.getCountry(), vo.getRegion(), vo.getCity(), vo.getIsp()));
        return vo;
    }

    /**
     * 拼接展示用归属地文本：优先 addr，否则国家+省+市，可选追加运营商。
     */
    private String buildDisplay(String addr, String country, String region, String city, String isp) {
        if (StrUtil.isNotBlank(addr)) {
            return addr.trim();
        }
        List<String> parts = new ArrayList<>();
        if (StrUtil.isNotBlank(country)) {
            parts.add(country);
        }
        if (StrUtil.isNotBlank(region)) {
            parts.add(region);
        }
        if (StrUtil.isNotBlank(city)) {
            parts.add(city);
        }
        String location = String.join(" ", parts);
        if (StrUtil.isNotBlank(isp)) {
            location = StrUtil.isBlank(location) ? isp : location + " | " + isp;
        }
        return StrUtil.blankToDefault(location, UNKNOWN_LOCATION);
    }

    /**
     * 判断是否为可查询的公网 IP（合法且非内网）。
     */
    private boolean isResolvablePublicIp(String ip) {
        return IpUtils.isValidIp(ip) && !IpUtils.isInternalIp(ip);
    }

    /**
     * 判断归属地是否为未知占位。
     */
    private boolean isUnknown(IpLocationVO vo) {
        return vo == null || UNKNOWN_LOCATION.equals(vo.getLocation());
    }

    /**
     * 构建内网 IP 归属地 VO。
     */
    private IpLocationVO buildInternal(String ip) {
        IpLocationVO vo = new IpLocationVO();
        vo.setIp(ip);
        vo.setLocation(INTERNAL_LOCATION);
        return vo;
    }

    /**
     * 构建未知归属地 VO。
     */
    private IpLocationVO buildUnknown(String ip) {
        IpLocationVO vo = new IpLocationVO();
        vo.setIp(ip);
        vo.setLocation(UNKNOWN_LOCATION);
        return vo;
    }

    /**
     * 深拷贝归属地 VO，避免缓存对象被外部修改。
     */
    private IpLocationVO copyOf(IpLocationVO source) {
        IpLocationVO copy = new IpLocationVO();
        copy.setIp(source.getIp());
        copy.setCountry(source.getCountry());
        copy.setRegion(source.getRegion());
        copy.setCity(source.getCity());
        copy.setIsp(source.getIsp());
        copy.setLocation(source.getLocation());
        return copy;
    }
}
