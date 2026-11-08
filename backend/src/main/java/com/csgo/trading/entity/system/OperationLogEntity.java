package com.csgo.trading.entity.system;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
import com.csgo.trading.entity.user.User;

/**
 * 操作审计日志实体，对应数据库表 {@code operation_log}。
 * <p>
 * 记录用户在 CSGO 交易记账系统中的关键 API 调用，包括请求参数、执行结果、
 * 客户端 IP 及归属地信息，用于安全审计、故障排查与行为追踪。
 * </p>
 */
@Data
@TableName("operation_log")
public class OperationLogEntity {
    /** 日志主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 操作用户 ID，关联 {@link User#id} */
    private Long userId;
    /** 操作用户名（冗余存储，便于查询展示） */
    private String username;
    /** 操作描述，如「购入饰品」「卖出饰品」等业务语义 */
    private String operation;
    /** 请求的 Controller 方法签名，如 {@code ItemController.purchase} */
    private String method;
    /** 请求入参 JSON 字符串 */
    private String params;
    /** 响应结果摘要或 JSON 字符串 */
    private String result;
    /** 客户端 IP 地址 */
    private String ip;
    /** IP 归属国家 */
    private String ipCountry;
    /** IP 归属省份/地区 */
    private String ipRegion;
    /** IP 归属城市 */
    private String ipCity;
    /** IP 所属运营商（ISP） */
    private String ipIsp;
    /** IP 归属地格式化展示文本，如「福建省宁德市 移动」 */
    private String ipLocation;
    /** 执行状态，如 SUCCESS、FAIL */
    private String status;
    /** 失败时的错误信息 */
    private String errorMsg;
    /** 接口执行耗时，单位毫秒 */
    private Long executionTime;
    /** 日志记录创建时间 */
    private LocalDateTime createTime;
}
