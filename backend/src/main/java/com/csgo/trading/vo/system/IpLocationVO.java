package com.csgo.trading.vo.system;

import lombok.Data;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * IP 归属地信息视图对象。
 * <p>
 * 封装客户端 IP 地址及其解析后的地理归属信息，用于登录响应、
 * 操作日志展示等场景，帮助用户识别异常登录来源。
 * </p>
 */

@Data

@Schema(description = "IP 归属地信息视图对象")
public class IpLocationVO {

    /** 客户端 IP 地址 */
    @Schema(description = "客户端 IP 地址")
    private String ip;
    /** 归属国家 */
    @Schema(description = "归属国家")
    private String country;
    /** 归属省份/地区 */
    @Schema(description = "归属省份/地区")
    private String region;
    /** 归属城市 */
    @Schema(description = "归属城市")
    private String city;
    /** 所属运营商（ISP） */
    @Schema(description = "所属运营商（ISP）")
    private String isp;
    /** 格式化归属地展示文本，如「福建省宁德市 移动」 */
    @Schema(description = "格式化归属地展示文本，如「福建省宁德市 移动」")
    private String location;
}
