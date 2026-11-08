package com.csgo.trading.annotation;

import java.lang.annotation.*;

/**
 * 用户认证操作日志注解。
 * 标注在登录、注册、登出、找回密码等认证相关控制器方法上。
 * 由 {@link com.csgo.trading.aspect.AuthLogAspect} 拦截并记录审计日志，自动脱敏密码与 Token。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AuthLog {

    /**
     * 认证操作类型，决定日志中的 operation 字段前缀及参数采集策略。
     * 必填项，如 LOGIN、REGISTER 等，对应中文描述会自动写入日志。
     * @return 认证操作类型枚举值
     */
    AuthType type();

    /**
     * 操作的补充描述，追加在类型中文名之后。
     * 例如 type=LOGIN 且 description="手机号登录" 时，日志 operation 为「登录 - 手机号登录」。
     * @return 补充描述文字，默认为空字符串
     */
    String description() default "";

    /**
     * 是否记录请求参数到审计日志。
     * 默认为 false，避免密码等敏感信息泄露；设为 true 时由切面自动脱敏 password 字段。
     * @return true 表示记录脱敏后的参数，false 表示仅记录用户名
     */
    boolean recordParams() default false;

    /**
     * 认证操作类型枚举，定义系统支持的安全审计场景。
     * 每种类型对应固定的中文描述，供 {@link com.csgo.trading.aspect.AuthLogAspect} 写入日志。
     */
    enum AuthType {
        /** 用户登录操作 */
        LOGIN("登录"),
        /** 用户注册操作 */
        REGISTER("注册"),
        /** 用户登出操作 */
        LOGOUT("登出"),
        /** 忘记密码/重置密码操作 */
        FORGOT_PASSWORD("忘记密码"),
        /** 已登录用户修改密码操作 */
        CHANGE_PASSWORD("修改密码"),
        /** 发送邮箱验证码操作 */
        SEND_CODE("发送验证码");
        private final String description;
        /**
         * 构造认证操作类型枚举，绑定中文描述。
         * @param description 面向审计日志的中文操作名称
         */
        AuthType(String description) {
            this.description = description;
        }

        /**
         * 获取该认证类型的中文描述文字。
         * 由 {@link com.csgo.trading.aspect.AuthLogAspect} 用作日志 operation 字段的基础内容。
         * @return 中文操作描述，如「登录」「注册」
         */
        public String getDescription() {
            return description;
        }
    }
}
