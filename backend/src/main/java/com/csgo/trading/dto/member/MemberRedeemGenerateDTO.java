package com.csgo.trading.dto.member;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 批量生成会员兑换码的请求体。
 */
@Data
public class MemberRedeemGenerateDTO {
    /** 兑换后等级 */
    @NotBlank(message = "会员等级不能为空")
    private String level;
    /** 兑换时长（天） */
    @Min(value = 1, message = "时长至少 1 天")
    @Max(value = 3650, message = "时长最多 3650 天")
    private Integer durationDays;
    /** 生成数量 */
    @Min(value = 1, message = "数量至少 1")
    @Max(value = 500, message = "单次最多生成 500 个")
    private Integer quantity;
    /** 兑换码本身有效期，NULL 表示永久 */
    private LocalDateTime expireTime;
    /** 备注 */
    private String remark;
}
