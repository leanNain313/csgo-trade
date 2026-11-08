package com.csgo.trading.mapper.payment;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.payment.RefundRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 退款流水数据访问。
 */
@Mapper
public interface RefundRecordMapper extends BaseMapper<RefundRecord> {
}
