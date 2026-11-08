package com.csgo.trading.mapper.payment;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.payment.PayRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付流水数据访问。
 */
@Mapper
public interface PayRecordMapper extends BaseMapper<PayRecord> {
}
