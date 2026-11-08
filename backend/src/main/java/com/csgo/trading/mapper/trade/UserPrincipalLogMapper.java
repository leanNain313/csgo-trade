package com.csgo.trading.mapper.trade;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.trade.UserPrincipalLog;

/**
 * 用户本金流水数据访问，映射表 {@code user_principal_log}。
 * <p>
 * 个人中心在调整本金时插入流水，总览接口按用户倒序读取最近若干条。
 * </p>
 */
public interface UserPrincipalLogMapper extends BaseMapper<UserPrincipalLog> {
}
