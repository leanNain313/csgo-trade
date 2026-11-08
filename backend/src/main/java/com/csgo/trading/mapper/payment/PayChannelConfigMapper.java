package com.csgo.trading.mapper.payment;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.payment.PayChannelConfig;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付渠道配置数据访问。
 */
@Mapper
public interface PayChannelConfigMapper extends BaseMapper<PayChannelConfig> {
}
