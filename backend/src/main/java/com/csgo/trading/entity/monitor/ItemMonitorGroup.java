package com.csgo.trading.entity.monitor;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 饰品监控分组实体，对应数据库表 {@code item_monitor_group}。
 * <p>
 * 每个登录用户维护自己的关注分组（如「步枪」「高波动」），分组之间互不可见。
 * 创建人只保存 {@code userId}，分组名称与备注直接存在本表。
 * </p>
 */
@Data
@TableName("item_monitor_group")
public class ItemMonitorGroup {
    /** 分组主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 创建人 ID，查询与写操作必须按该字段隔离 */
    private Long userId;
    /** 分组名称，同一用户下唯一，作为前端标签页标题 */
    private String groupName;
    /** 分组备注 */
    private String remark;
    /** 排序值，越小越靠前 */
    private Integer sortOrder;
    /** 状态：1=启用，0=停用 */
    private Integer status;
    /** 创建时间 */
    private LocalDateTime createTime;
    /** 最后更新时间 */
    private LocalDateTime updateTime;
}
