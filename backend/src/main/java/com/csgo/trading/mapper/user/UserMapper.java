package com.csgo.trading.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.user.User;

/**
 * 系统用户数据访问层，映射数据库表 {@code user} 至实体 {@link User}。
 * <p>
 * 继承 MyBatis-Plus {@link BaseMapper} 提供标准 CRUD 操作，用于用户注册、
 * 登录验证、密码重置等账号管理场景。复杂查询（如按邮箱查找）通过
 * {@link com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper} 在 Service 层组装。
 * 典型用法：由 {@link com.csgo.trading.service.user.impl.UserServiceImpl} 注入调用。
 * </p>
 */
public interface UserMapper extends BaseMapper<User> {
}
