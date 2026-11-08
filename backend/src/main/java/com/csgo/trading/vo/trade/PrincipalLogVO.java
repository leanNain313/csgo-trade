package com.csgo.trading.vo.trade;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 个人中心本金流水视图。
 * <p>
 * 由 {@link com.csgo.trading.entity.trade.UserPrincipalLog} 转出，只包含页面需要展示的字段。
 * </p>
 */
@Data
@Schema(description = "本金变动流水")
public class PrincipalLogVO {
    /** 流水 ID */
    @Schema(description = "流水 ID")
    private Long id;
    /** 变动方向：ADD 增加，SUB 减少 */
    @Schema(description = "变动方向：ADD 增加，SUB 减少")
    private String changeType;
    /** 变动金额，单位元，始终为正 */
    @Schema(description = "变动金额，单位元")
    private BigDecimal amount;
    /** 变动后的本金，单位元 */
    @Schema(description = "变动后的本金，单位元")
    private BigDecimal principalAfter;
    /** 备注，可为空 */
    @Schema(description = "备注")
    private String remark;
    /** 变动时间 */
    @Schema(description = "变动时间")
    private LocalDateTime createTime;
}
