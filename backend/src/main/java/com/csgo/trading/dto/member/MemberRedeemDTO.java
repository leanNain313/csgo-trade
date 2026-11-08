package com.csgo.trading.dto.member;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 用户核销会员兑换码请求体。
 */
@Data
public class MemberRedeemDTO {
    /** 兑换码 */
    @NotBlank(message = "请输入兑换码")
    private String code;
}
