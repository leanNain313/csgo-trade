package com.csgo.trading.entity.openapi;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开放平台访问令牌，对应表 {@code open_api_token}。
 * <p>
 * 库里只保存 SHA-256 摘要和明文前缀。明文仅在创建、重置时返回给管理员一次。
 * 停用后拦截器直接拒绝，已登记的 IP 白名单仍保留。
 * {@code allowAllIp = 1} 时任意来源 IP 都可调用；为 0 时只允许该令牌白名单中的 IP。
 * </p>
 */
@Data
@TableName("open_api_token")
public class OpenApiToken {
    /** 启用 */
    public static final String ENABLED = "ENABLED";
    /** 停用 */
    public static final String DISABLED = "DISABLED";
    /** 不校验 IP，任意来源都可调用 */
    public static final Integer ALLOW_ALL_IP = 1;
    /** 只允许白名单中的 IP */
    public static final Integer IP_WHITELIST_ONLY = 0;
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 归属用户 ID，NULL 表示平台令牌（仅管理员管理） */
    private Long userId;
    /** 调用方名称，管理界面展示 */
    private String name;
    /** 令牌 SHA-256 十六进制摘要，唯一 */
    private String tokenHash;
    /** 明文令牌前 8 位，界面辨认用，不能当凭证 */
    private String tokenPrefix;
    /** {@link #ENABLED} 或 {@link #DISABLED} */
    private String status;
    /** 1 表示全 IP 开放，0 表示只允许白名单 */
    private Integer allowAllIp;
    /** 备注，可空 */
    private String remark;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 更新时间 */
    private LocalDateTime updateTime;
}
