package com.csgo.trading.entity.member;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员权益档位，对应表 {@code member_plan}。
 * <p>
 * 固定三档 FREE / PLUS / PRO。额度字段可在后台「会员权益管理」自由调整：
 * 数值 {@code -1} 统一表示不限制；{@code openApiEnabled} 为 0 时该等级不能使用开放接口。
 * 会员等级只决定额度，不参与 RBAC 权限分配。
 * </p>
 */
@Data
@TableName("member_plan")
public class MemberPlan {
    /** 不限制 */
    public static final int UNLIMITED = -1;

    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 等级编码：FREE / PLUS / PRO */
    private String level;
    /** 等级名称 */
    private String levelName;
    /** 一句话卖点 */
    private String description;
    /** 每月价格（人民币） */
    private BigDecimal priceMonth;
    /** 监控分组上限，-1 不限 */
    private Integer monitorGroupLimit;
    /** 监控饰品总数上限，-1 不限 */
    private Integer monitorItemLimit;
    /** 1 开放接口可用，0 不可用 */
    private Integer openApiEnabled;
    /** 可创建令牌数，-1 不限 */
    private Integer openApiTokenLimit;
    /** 每个令牌每分钟调用上限，-1 跟随接口配置 */
    private Integer openApiRateLimitPerMinute;
    /** AI 每月可用次数，-1 不限（预留） */
    private Integer aiMonthlyLimit;
    /** 展示排序 */
    private Integer sortOrder;
    /** 1 上架，0 下架 */
    private Integer status;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
