package com.csgo.trading.service.user;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.dto.user.AdminUserCreateDTO;
import com.csgo.trading.dto.user.AdminUserResetPasswordDTO;
import com.csgo.trading.dto.user.AdminUserRoleDTO;
import com.csgo.trading.dto.user.AdminUserStatusDTO;
import com.csgo.trading.vo.user.AdminUserVO;

/**
 * 管理员用户管理服务。
 */
public interface AdminUserService {

    PageResult<AdminUserVO> page(Long current, Long size, String keyword, String role, Integer status);

    AdminUserVO create(AdminUserCreateDTO dto);

    void updateRole(Long id, AdminUserRoleDTO dto);

    void updateStatus(Long id, AdminUserStatusDTO dto);

    void resetPassword(Long id, AdminUserResetPasswordDTO dto);
}
