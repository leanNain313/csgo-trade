package com.csgo.trading.dto.user;

import lombok.Data;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * RBAC 用户鉴权快照，写入 Redis 缓存后按 userId 读取。
 * <p>
 * 只保存运行时判定权限所需的最小信息：角色编码、权限码和主角色。
 * 角色或权限变更时会主动失效对应用户的缓存。
 * </p>
 */
@Data
public class UserAuthCache {

    /** 用户拥有的角色编码 */
    private Set<String> roles = new LinkedHashSet<>();
    /** 用户拥有的权限码 */
    private Set<String> permissions = new LinkedHashSet<>();
    /** 主角色，ADMIN 优先 */
    private String primaryRole;
}
