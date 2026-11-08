package com.csgo.trading.dto.member;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 后台修改会员权益档位的请求体。
 */
@Data
public class MemberPlanUpdateDTO {
    /** 等级编码，不可修改，用于定位档位 */
    @NotBlank(message = "等级不能为空")
    private String level;
    /** 等级名称 */
    private String levelName;
    /** 一句话卖点 */
    private String description;
    /** 每月价格 */
    private BigDecimal priceMonth;
    /** 监控分组上限，-1 不限 */
    private Integer monitorGroupLimit;
    /** 监控饰品上限，-1 不限 */
    private Integer monitorItemLimit;
    /** 1 开放接口可用 */
    private Integer openApiEnabled;
    /** 可创建令牌数，-1 不限 */
    private Integer openApiTokenLimit;
    /** 每个令牌每分钟调用上限，-1 跟随接口配置 */
    private Integer openApiRateLimitPerMinute;
    /** AI 每月次数，-1 不限 */
    private Integer aiMonthlyLimit;
    /** 排序 */
    private Integer sortOrder;
    /** 1 上架，0 下架 */
    private Integer status;
}
