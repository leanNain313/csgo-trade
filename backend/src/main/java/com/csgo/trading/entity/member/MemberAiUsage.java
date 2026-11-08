package com.csgo.trading.entity.member;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 使用次数，对应表 {@code member_ai_usage}。
 * <p>
 * 按用户 + 月份统计。本期只建表与封装服务，不接入任何 AI 调用，
 * 后续接入时直接调用 {@code MemberAiQuotaService} 扣减。
 * </p>
 */
@Data
@TableName("member_ai_usage")
public class MemberAiUsage {
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 用户 ID */
    private Long userId;
    /** 统计周期 yyyy-MM */
    private String period;
    /** 已使用次数 */
    private Integer usedCount;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
