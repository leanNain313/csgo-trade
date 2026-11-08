package com.csgo.trading.entity.trade;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.csgo.trading.entity.user.User;

/**
 * 用户本金账户，对应数据库表 {@code user_principal}。
 * <p>
 * 每个用户一行，记录经过增加、减少后的当前原始本金。个人中心的剩余本金和目前总金额
 * 都以此为起点，再结合已实现盈亏与库存市价计算，不把本金写进交易流水。
 * </p>
 */
@Data
@TableName("user_principal")
public class UserPrincipal {
    /** 账户主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属用户 ID，关联 {@link User#id}，全表唯一 */
    private Long userId;
    /** 当前本金，单位元，增加为正方向、减少为反方向，不允许为负 */
    private BigDecimal principal;
    /** 账户创建时间 */
    private LocalDateTime createTime;
    /** 最近一次本金变动时间 */
    private LocalDateTime updateTime;
}
