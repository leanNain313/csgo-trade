package com.csgo.trading.service.member;

import com.csgo.trading.dto.member.MemberPlanUpdateDTO;
import com.csgo.trading.entity.member.MemberPlan;
import com.csgo.trading.vo.member.MemberPlanVO;

import java.util.List;

/**
 * 会员权益档位服务：读取与后台维护三档额度，并解析用户当前生效档位。
 */
public interface MemberPlanService {
    /**
     * 全部档位（含下架），后台用。
     * @return 档位列表
     */
    List<MemberPlanVO> listAll();

    /**
     * 上架档位，会员中心展示用。
     * @return 上架档位列表
     */
    List<MemberPlanVO> listEnabled();

    /**
     * 按等级编码取档位，未命中回落到 FREE。
     * @param level 等级编码
     * @return 档位
     */
    MemberPlan planByLevel(String level);

    /**
     * 解析用户当前生效档位：会员到期自动回落 FREE。
     * @param userId 用户 ID
     * @return 生效档位
     */
    MemberPlan effectivePlan(Long userId);

    /**
     * 解析用户当前生效等级编码。
     * @param userId 用户 ID
     * @return 等级编码
     */
    String effectiveLevel(Long userId);

    /**
     * 后台更新档位额度。
     * @param dto 档位信息
     * @return 更新后的档位
     */
    MemberPlanVO update(MemberPlanUpdateDTO dto);
}
