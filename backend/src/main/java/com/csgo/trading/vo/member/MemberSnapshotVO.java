package com.csgo.trading.vo.member;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 当前用户会员快照：等级、到期时间、权益、用量、角色与权限码。
 * <p>
 * 前端登录后与个人中心、会员中心都读这份数据渲染。
 * </p>
 */
@Data
public class MemberSnapshotVO {
    /** 用户 ID */
    private Long userId;
    /** 用户名 */
    private String username;
    /** 主角色 */
    private String role;
    /** 生效会员等级 */
    private String memberLevel;
    /** 会员等级名称 */
    private String memberLevelName;
    /** 会员到期时间，NULL 表示免费 */
    private LocalDateTime memberExpireTime;
    /** 会员是否已到期（到期后等级按 FREE 计算） */
    private Boolean expired;
    /** 当前生效的权益档位 */
    private MemberPlanVO plan;
    /** 各项额度用量 */
    private MemberUsageVO usage;
    /** 用户角色编码集合 */
    private List<String> roles;
    /** 用户权限码集合 */
    private List<String> permissions;
}
