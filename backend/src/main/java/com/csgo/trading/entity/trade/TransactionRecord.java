package com.csgo.trading.entity.trade;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 饰品交易流水实体，对应数据库表 {@code transaction_record}。
 * <p>
 * 记录 CSGO 饰品每一次购入（BUY）或卖出（SELL）的成交信息，是盈亏统计、
 * 交易历史查询与报表图表的数据来源。卖出记录会额外计算平台手续费、
 * 已实现盈亏及收益率。
 * </p>
 */
@Data
@TableName("transaction_record")
public class TransactionRecord {
    /** 交易记录主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 关联饰品 ID，对应 {@link Item#id} */
    private Long itemId;
    /** 交易类型：BUY（购入）或 SELL（卖出） */
    private String transactionType;
    /** 成交价格，单位元（人民币） */
    private BigDecimal price;
    /** 实际成交时间（用户录入的购入/卖出时间） */
    private LocalDateTime transactionTime;
    /** 平台服务费率（百分比），仅卖出记录有效，如 2.5 表示 2.5% */
    private BigDecimal platformFeeRate;
    /** 已实现盈亏金额，仅卖出记录有效，= 卖出价 - 购入价 - 平台手续费 */
    private BigDecimal profit;
    /** 已实现收益率（百分比），仅卖出记录有效 */
    private BigDecimal profitRate;
    /** 记录创建时间 */
    private LocalDateTime createTime;
    /** 记录最后更新时间（如用户修改交易价格或时间） */
    private LocalDateTime updateTime;
}
