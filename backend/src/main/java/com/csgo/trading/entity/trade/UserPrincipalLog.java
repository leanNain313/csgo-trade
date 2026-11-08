package com.csgo.trading.entity.trade;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.csgo.trading.entity.user.User;

/**
 * 用户本金变动流水，对应数据库表 {@code user_principal_log}。
 * <p>
 * 每次增加或减少本金写一条记录，金额始终为正，方向由 {@link #changeType} 表示。
 * 供个人中心展示最近的本金操作，不参与库存盈亏计算。
 * </p>
 */
@Data
@TableName("user_principal_log")
public class UserPrincipalLog {
    /** 流水主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属用户 ID，关联 {@link User#id} */
    private Long userId;
    /** 变动方向：ADD 增加，SUB 减少 */
    private String changeType;
    /** 变动金额，单位元，始终为正数 */
    private BigDecimal amount;
    /** 本次变动后的本金，单位元 */
    private BigDecimal principalAfter;
    /** 用户填写的备注，可为空 */
    private String remark;
    /** 流水写入时间 */
    private LocalDateTime createTime;
}
