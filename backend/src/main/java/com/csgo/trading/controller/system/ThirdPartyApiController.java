package com.csgo.trading.controller.system;

import com.csgo.trading.common.Result;
import com.csgo.trading.service.system.ThirdPartyApiService;
import com.csgo.trading.vo.system.ThirdPartyApiStatusVO;
import lombok.RequiredArgsConstructor;
import com.csgo.trading.annotation.RequirePermission;
import com.csgo.trading.constant.PermissionCodes;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;

/**
 * 第三方接口监控接口。
 * <p>
 * 路径前缀 {@code /api/admin/third-party-apis}。列表展示 YAML 中配置的接口最近状态；
 * 手动测试立即返回，执行情况写入任务中心。仅管理员可访问。
 * </p>
 */
@Tag(name = "第三方接口", description = "接口探活状态、手动测试与启停")
@RestController
@RequestMapping("/api/admin/third-party-apis")
@RequiredArgsConstructor
@CrossOrigin
@RequirePermission(PermissionCodes.SYSTEM_THIRD_PARTY)
public class ThirdPartyApiController {

    private final ThirdPartyApiService thirdPartyApiService;

    /**
     * 查询第三方接口状态。
     * @return 按配置顺序排列的状态列表
     */
    @Operation(summary = "查询第三方接口状态")
    @GetMapping
    public Result<List<ThirdPartyApiStatusVO>> list() {
        return Result.success(thirdPartyApiService.list());
    }

    /**
     * 手动测试指定接口。接口立即返回，不表示探活已经完成。
     * @param code 配置中的接口编码
     * @return queued 标记与任务中心提示
     */
    @Operation(summary = "手动测试指定接口")
    @PostMapping("/{code}/test")
    public Result<Map<String, Object>> test(@Parameter(description = "配置中的接口编码") @PathVariable String code) {
        thirdPartyApiService.submitTest(code);
        Map<String, Object> data = new HashMap<>();
        data.put("queued", true);
        data.put("message", "请在任务中心查看执行情况");
        return Result.success(data);
    }
}
