package com.csgo.trading.vo.monitor;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 饰品监控记录视图。
 * <p>
 * 展示加入监控时从市场目录拷贝的中文名、英文名、图片和磨损。归属用创建人 ID 和分组 ID 表示。
 * {@code currentPrice} 由列表接口从市价缓存填充。
 * </p>
 */
@Data
@Schema(description = "饰品监控记录视图")
public class ItemMonitorVO {
    /** 监控记录主键 ID */
    @Schema(description = "监控记录主键 ID")
    private Long id;
    /** 创建人 ID */
    @Schema(description = "创建人 ID")
    private Long userId;
    /** 所属分组 ID */
    @Schema(description = "所属分组 ID")
    private Long groupId;
    /** CSQAQ 饰品 good_id */
    @Schema(description = "CSQAQ 饰品 good_id")
    private Integer goodId;
    /** 饰品中文名 */
    @Schema(description = "饰品中文名")
    private String name;
    /** 饰品英文名（Steam 市场哈希名） */
    @Schema(description = "饰品英文名（Steam 市场哈希名）")
    private String marketHashName;
    /** 饰品缩略图 URL */
    @Schema(description = "饰品缩略图 URL")
    private String imageUrl;
    /** 磨损等级 */
    @Schema(description = "磨损等级")
    private String wearLevel;
    /** 用户备注 */
    @Schema(description = "用户备注")
    private String remark;
    /** 排序值 */
    @Schema(description = "排序值")
    private Integer sortOrder;
    /** 状态：1=监控中，0=暂停 */
    @Schema(description = "状态：1=监控中，0=暂停")
    private Integer status;
    /** 当前市场价，仅列表接口从 Redis Hash 填充，不是表字段 */
    @Schema(description = "当前市场价，仅列表接口从 Redis Hash 填充，不是表字段")
    private BigDecimal currentPrice;
    /** 加入监控的时间 */
    @Schema(description = "加入监控的时间")
    private LocalDateTime createTime;
    /** 最后更新时间 */
    @Schema(description = "最后更新时间")
    private LocalDateTime updateTime;
}
