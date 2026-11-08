package com.csgo.trading.vo.monitor;

import lombok.Data;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 饰品监控分组视图。
 * <p>
 * 返回给当前用户的分组标签数据。{@code itemCount} 不是表字段，由列表接口按该用户的监控记录汇总。
 * </p>
 */
@Data
@Schema(description = "饰品监控分组视图")
public class ItemMonitorGroupVO {
    /** 分组主键 ID */
    @Schema(description = "分组主键 ID")
    private Long id;
    /** 创建人 ID */
    @Schema(description = "创建人 ID")
    private Long userId;
    /** 分组名称，前端标签页标题 */
    @Schema(description = "分组名称，前端标签页标题")
    private String groupName;
    /** 分组备注 */
    @Schema(description = "分组备注")
    private String remark;
    /** 排序值，越小越靠前 */
    @Schema(description = "排序值，越小越靠前")
    private Integer sortOrder;
    /** 状态：1=启用，0=停用 */
    @Schema(description = "状态：1=启用，0=停用")
    private Integer status;
    /** 该分组下当前用户的监控饰品数量，仅列表接口填充 */
    @Schema(description = "该分组下当前用户的监控饰品数量，仅列表接口填充")
    private Long itemCount;
    /** 创建时间 */
    @Schema(description = "创建时间")
    private LocalDateTime createTime;
    /** 最后更新时间 */
    @Schema(description = "最后更新时间")
    private LocalDateTime updateTime;
}
