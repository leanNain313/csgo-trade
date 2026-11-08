package com.csgo.trading.service.member;

import com.csgo.trading.entity.member.MemberPlan;
import com.csgo.trading.vo.member.MemberUsageVO;

/**
 * 会员额度服务：统计用量并在写入前做额度校验。
 * <p>
 * 上限全部来自 {@link MemberPlan}，{@code -1} 表示不限制。校验失败抛出的提示会直接展示给用户，
 * 因此文案里带上当前等级名称与升级建议。
 * </p>
 */
public interface MemberQuotaService {
    /**
     * 统计用户在指定档位下的各项用量。
     * @param userId 用户 ID
     * @param plan 生效档位
     * @return 用量视图
     */
    MemberUsageVO usage(Long userId, MemberPlan plan);

    /**
     * 校验是否还能新建监控分组。
     * @param userId 用户 ID
     */
    void assertMonitorGroupQuota(Long userId);

    /**
     * 校验监控饰品总数是否超限。
     * @param userId 用户 ID
     * @param incoming 本次新增数量
     */
    void assertMonitorItemQuota(Long userId, int incoming);

    /**
     * 校验当前等级是否可以使用开放接口。
     * @param userId 用户 ID
     */
    void assertOpenApiAvailable(Long userId);

    /**
     * 校验令牌数量是否超限。
     * @param userId 用户 ID
     * @param currentTokenCount 当前已有令牌数
     */
    void assertApiTokenQuota(Long userId, long currentTokenCount);

    /**
     * 计算令牌实际生效的每分钟调用上限：取接口配置与等级额度中较小者。
     * @param userId 用户 ID
     * @param endpointLimit 接口自身每分钟上限
     * @return 生效上限，-1 表示不限
     */
    int effectiveApiRateLimit(Long userId, int endpointLimit);
}
