package com.csgo.trading.dto.member;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员为用户开通或续期会员的请求体。
 * <p>
 * {@code durationDays} 与 {@code expireTime} 二选一：填写到期时间时以到期时间为准，
 * 否则按天数为当前会员到期时间（同等级顺延）计算。
 * </p>
 */
@Data
public class MemberGrantDTO {
    /** 目标等级：FREE / PLUS / PRO */
    @NotBlank(message = "会员等级不能为空")
    private String level;
    /** 时长（天），与 expireTime 二选一 */
    private Integer durationDays;
    /** 到期时间，优先于 durationDays */
    private LocalDateTime expireTime;
    /** 备注 */
    private String remark;
}
