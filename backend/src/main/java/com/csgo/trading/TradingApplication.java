package com.csgo.trading;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * CSGO 饰品交易记录系统 Spring Boot 应用启动类。
 * 负责引导整个后端服务的组件扫描、自动配置与 MyBatis Mapper 注册。
 * 作为 JVM 进程入口，启动后将加载 Web、Redis、定时任务、缓存等全部基础设施模块。
 */
@SpringBootApplication
@MapperScan("com.csgo.trading.mapper")
public class TradingApplication {

    /**
     * 应用程序主入口方法，启动 Spring Boot 容器并初始化所有 Bean。
     * 通过 {@link SpringApplication#run} 加载配置文件、数据源连接及拦截器等运行时组件。
     * 命令行参数会传递给 Spring 上下文，可用于覆盖 profile 或外部化配置项。
     * @param args 命令行启动参数，可为空
     */
    public static void main(String[] args) {
        SpringApplication.run(TradingApplication.class, args);
    }
}
