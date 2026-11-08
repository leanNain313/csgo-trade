package com.csgo.trading.mapper.trade;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.trade.UserPrincipal;

/**
 * 用户本金账户数据访问，映射表 {@code user_principal}。
 * <p>
 * 只提供 MyBatis-Plus 基础读写。按用户查询、行锁和金额更新放在个人中心服务里用条件构造器完成。
 * </p>
 */
public interface UserPrincipalMapper extends BaseMapper<UserPrincipal> {
}
