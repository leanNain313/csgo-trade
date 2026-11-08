package com.csgo.trading.dto.monitor;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 从当前用户库存导入监控饰品的请求体。
 * <p>
 * 只接受库存里已有的 {@code goodId}。同一分组内相同饰品只会保留一条，
 * 已存在的由服务层跳过。名称、图片和磨损仍从市场目录拷贝。
 * </p>
 */
@Data
@Schema(description = "从当前用户库存导入监控饰品的请求体")
public class ItemMonitorImportDTO {
    /** 目标分组 ID，必须属于当前登录用户 */
    @Schema(description = "目标分组 ID，必须属于当前登录用户", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "分组ID不能为空")
    private Long groupId;
    /** 要导入的饰品 good_id，来自本人持有中的库存，去重后一次最多 200 个 */
    @Schema(description = "要导入的饰品 good_id，来自本人持有中的库存，去重后一次最多 200 个", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "请选择要导入的饰品")
    @Size(max = 200, message = "一次最多导入 200 件饰品")
    private List<Integer> goodIds;
}
