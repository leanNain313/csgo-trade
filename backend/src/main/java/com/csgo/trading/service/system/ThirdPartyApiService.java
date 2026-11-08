package com.csgo.trading.service.system;

import com.csgo.trading.vo.system.ThirdPartyApiStatusVO;

import java.util.List;

/**
 * 第三方接口监控：列出 YAML 中的接口、手动测试，以及每小时定时探活。
 */
public interface ThirdPartyApiService {

    /**
     * 按配置顺序返回接口状态。缺行时补一条 UNKNOWN。
     * @return 监控列表
     */
    List<ThirdPartyApiStatusVO> list();

    /**
     * 手动测试。爬取服务入队后立即返回；其余接口另写任务中心记录并在后台执行。
     * @param code 接口编码
     */
    void submitTest(String code);

    /**
     * 开启或关闭单个接口的探活。关闭后定时探活跳过该接口，手动测试也会拒绝。
     * @param code 接口编码
     * @param enabled true 开启，false 关闭
     */
    void setEnabled(String code, boolean enabled);

    /**
     * 定时探活全部接口。单个接口 DOWN 或入队失败只写入说明，不让整次调度失败。
     * @return 调度结果摘要
     */
    String probeScheduled();
}
