package com.csgo.trading.dto.user;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 全量保存用户角色请求体。
 */
@Data
public class RbacUserRoleSaveDTO {
    /** 用户 ID */
    @NotNull(message = "用户不能为空")
    private Long userId;
    /** 角色 ID，至少一个 */
    private List<Long> roleIds;
}
