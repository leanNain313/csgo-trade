package com.csgo.trading.entity.openapi;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 开放平台 IP 白名单，对应表 {@code open_api_ip_whitelist}。
 * <p>
 * 每条记录只对一个令牌生效。未开启全 IP 开放、且该令牌没有任何记录时，开放接口拦截器拒绝其全部调用。
 * </p>
 */
@Data
@TableName("open_api_ip_whitelist")
public class OpenApiIpWhitelist {
    /** 主键 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 所属令牌 ID */
    private Long tokenId;
    /** 允许调用的客户端 IP，与拦截器解析结果一致 */
    private String ip;
    /** 备注，可空 */
    private String remark;
    /** 创建时间 */
    private LocalDateTime createTime;
}
