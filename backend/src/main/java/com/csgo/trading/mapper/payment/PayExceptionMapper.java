package com.csgo.trading.mapper.payment;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.payment.PayException;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付异常数据访问。
 */
@Mapper
public interface PayExceptionMapper extends BaseMapper<PayException> {
}
