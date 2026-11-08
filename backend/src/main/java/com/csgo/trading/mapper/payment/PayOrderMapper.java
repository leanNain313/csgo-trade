package com.csgo.trading.mapper.payment;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.payment.PayOrder;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商户支付订单数据访问。
 */
@Mapper
public interface PayOrderMapper extends BaseMapper<PayOrder> {
}
