package com.csgo.trading.entity.monitor;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
import com.csgo.trading.entity.item.MarketItem;

/**
 * 饰品监控实体，对应数据库表 {@code item_monitor}。
 * <p>
 * 记录某个用户在某个分组下关注的一件饰品。饰品中文名、英文名、图片和磨损
 * 在加入时从 {@link MarketItem} 拷贝，作为冗余快照，不随目录后续改名而变化。
 * 归属只保存创建人 ID 和分组 ID。
 * </p>
 */
@Data
@TableName("item_monitor")
public class ItemMonitor {
    /** 平台自身关注使用的用户 ID，不对应真实登录账号 */
    public static final Long PLATFORM_USER_ID = 0L;
    /** 平台关注分组名称，每个平台归属下只有这一组 */
    public static final String PLATFORM_GROUP_NAME = "平台监控";
    /** 监控记录主键 ID，自增 */
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 创建人 ID，查询与写操作必须按该字段隔离 */
    private Long userId;
    /** 所属监控分组 ID */
    private Long groupId;
    /** CSQAQ 饰品 good_id，同一用户同一分组内唯一 */
    private Integer goodId;
    /** 饰品中文名（冗余自 market_item.name） */
    private String name;
    /** 饰品英文名，即 Steam 市场哈希名（冗余自 market_item.market_hash_name） */
    private String marketHashName;
    /** 饰品缩略图 URL（冗余自 market_item.image_url） */
    private String imageUrl;
    /** 磨损等级（冗余自 market_item.wear_level） */
    private String wearLevel;
    /** 用户对该关注记录的备注 */
    private String remark;
    /** 展示顺序，越小越靠前。只给拖动排序使用，页面不展示这个值 */
    private Integer sortOrder;
    /** 状态：1=监控中，0=暂停 */
    private Integer status;
    /** 加入监控的时间 */
    private LocalDateTime createTime;
    /** 最后更新时间 */
    private LocalDateTime updateTime;
}
