package com.csgo.trading.mapper.system;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.csgo.trading.entity.system.ThirdPartyApiStatus;

/**
 * 第三方接口探活状态访问层，映射表 {@code third_party_api_status}。
 * 查询与回写在 {@link com.csgo.trading.service.system.impl.ThirdPartyApiStatusServiceImpl}，本接口不写 SQL。
 */
public interface ThirdPartyApiStatusMapper extends BaseMapper<ThirdPartyApiStatus> {
}
