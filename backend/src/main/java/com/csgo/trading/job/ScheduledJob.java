package com.csgo.trading.job;

/**
 * 一种定时任务的执行代码。
 * <p>
 * 新增任务类型时实现本接口并标成 Spring Bean。本接口只描述这段代码做什么，以及登记时带出的默认名称和 Cron。
 * 真正开始调度要等代码部署后，在定时任务页把这个类型登记进 {@code sys_scheduled_job}。同一种类型只能登记一次。
 * </p>
 */
public interface ScheduledJob {
    /**
     * 任务类型编码。全系统唯一，登记后同时作为任务标识。
     * @return 类型编码
     */
    String code();

    /**
     * 登记表单里的默认名称，保存前可以改。
     * @return 默认名称
     */
    String name();

    /**
     * 登记表单里的默认说明，保存前可以改。
     * @return 默认说明
     */
    String description();

    /**
     * 登记表单里的默认 Cron，保存前可以改。未登记前不会按这个表达式执行。
     * @return 默认 Cron
     */
    String defaultCron();

    /**
     * 执行一次该类型的任务。
     * @return 写入最近执行结果的摘要
     */
    String execute();
}
