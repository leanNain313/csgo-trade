package com.csgo.trading.service.member;

import com.csgo.trading.dto.member.MemberGrantDTO;
import com.csgo.trading.vo.member.MemberSnapshotVO;

import java.time.LocalDateTime;

/**
 * 会员服务：读取当前会员快照，以及开通 / 续期会员。
 */
public interface MemberService {
    /**
     * 当前用户的会员快照，含档位、用量、角色与权限码。
     * @param userId 用户 ID
     * @return 会员快照
     */
    MemberSnapshotVO snapshot(Long userId);

    /**
     * 管理员为用户开通或续期会员。
     * @param userId 用户 ID
     * @param dto 等级、时长或到期时间
     * @param operatorId 操作管理员 ID
     * @return 更新后的会员快照
     */
    MemberSnapshotVO grant(Long userId, MemberGrantDTO dto, Long operatorId);

    /**
     * 按等级与时长写入会员，供兑换码与管理端复用。
     * @param userId 用户 ID
     * @param level 目标等级
     * @param durationDays 时长（天），{@code expireTime} 优先
     * @param expireTime 到期时间，可空
     * @param source 来源：REDEEM / ADMIN / PAY
     * @param codeId 兑换码 ID，可空
     * @param operatorId 操作人 ID，可空
     * @param remark 备注
     * @return 新的到期时间，FREE 时返回 null
     */
    LocalDateTime apply(Long userId, String level, Integer durationDays, LocalDateTime expireTime,
                        String source, Long codeId, Long operatorId, String remark);
}
