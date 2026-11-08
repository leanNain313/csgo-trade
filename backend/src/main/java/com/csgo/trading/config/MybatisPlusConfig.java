package com.csgo.trading.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 框架扩展配置类。
 * 注册分页拦截器，使所有 Mapper 查询自动支持物理分页而无需手动编写 LIMIT 语句。
 * 数据库类型指定为 MySQL，与项目数据源配置保持一致。
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * 创建 MyBatis-Plus 拦截器链并注册 MySQL 分页内部拦截器。
     * 当 Service 层传入 {@link com.baomidou.mybatisplus.extension.plugins.pagination.Page} 参数时，
     * 拦截器会自动改写 SQL 追加 LIMIT/OFFSET 并执行 COUNT 查询获取总记录数。
     * 适用于交易记录列表、操作日志分页等所有带 Page 参数的 Mapper 方法。
     * @return 已添加分页拦截器的 MybatisPlusInterceptor 实例
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
