package com.csgo.trading.mapper.payment;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.payment.RefundTask;
import org.apache.ibatis.annotations.Mapper;

/**
 * 待退款任务数据访问。
 */
@Mapper
public interface RefundTaskMapper extends BaseMapper<RefundTask> {
}
