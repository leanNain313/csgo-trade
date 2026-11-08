package com.csgo.trading.vo.member;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员权益档位视图，用于会员中心与后台权益管理。
 */
@Data
public class MemberPlanVO {
    /** 主键 */
    private Long id;
    /** 等级编码：FREE / PLUS / PRO */
    private String level;
    /** 等级名称 */
    private String levelName;
    /** 一句话卖点 */
    private String description;
    /** 每月价格 */
    private BigDecimal priceMonth;
    /** 监控分组上限，-1 不限 */
    private Integer monitorGroupLimit;
    /** 监控饰品总数上限，-1 不限 */
    private Integer monitorItemLimit;
    /** 1 开放接口可用 */
    private Integer openApiEnabled;
    /** 可创建令牌数，-1 不限 */
    private Integer openApiTokenLimit;
    /** 每个令牌每分钟调用上限，-1 跟随接口配置 */
    private Integer openApiRateLimitPerMinute;
    /** AI 每月可用次数，-1 不限 */
    private Integer aiMonthlyLimit;
    /** 排序 */
    private Integer sortOrder;
    /** 1 上架，0 下架 */
    private Integer status;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
