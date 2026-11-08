package com.csgo.trading.service.member;

import com.csgo.trading.common.PageResult;
import com.csgo.trading.dto.member.MemberRedeemGenerateDTO;
import com.csgo.trading.vo.member.MemberRedeemCodeVO;
import com.csgo.trading.vo.member.MemberRedeemResultVO;

import java.util.List;

/**
 * 会员兑换码服务：管理员生成与停用，用户核销。
 */
public interface MemberRedeemCodeService {
    /**
     * 批量生成兑换码，等级与时长可自定义。
     * @param dto 等级、时长、数量、码有效期与备注
     * @param operatorId 创建管理员 ID
     * @return 本次生成的兑换码
     */
    List<MemberRedeemCodeVO> generate(MemberRedeemGenerateDTO dto, Long operatorId);

    /**
     * 分页查询兑换码。
     * @param current 页码
     * @param size 每页条数
     * @param level 等级，可空
     * @param status 状态，可空
     * @param keyword 兑换码或批次关键字，可空
     * @return 兑换码分页
     */
    PageResult<MemberRedeemCodeVO> page(Long current, Long size, String level, String status, String keyword);

    /**
     * 停用未使用的兑换码。
     * @param id 兑换码 ID
     */
    void disable(Long id);

    /**
     * 当前用户核销兑换码。
     * @param userId 用户 ID
     * @param code 兑换码
     * @return 核销结果
     */
    MemberRedeemResultVO redeem(Long userId, String code);
}
