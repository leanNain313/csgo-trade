package com.csgo.trading.entity.item;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 饰品类型实体（遗留分类），对应数据库表 {@code item_type}。
 * <p>
 * 早期版本使用的扁平化饰品类型分类（如步枪、手枪、刀具等）。
 * 新流程已迁移至两级分类体系 {@link ItemCategory}，本表保留用于
 * 兼容旧数据及历史交易记录的分类关联。
 * </p>
 */
@Data
@TableName("item_type")
@Schema(description = "饰品类型实体（遗留分类），对应数据库表 item_type")
public class ItemType {
    /** 类型主键 ID，自增 */
    @Schema(description = "类型主键 ID，自增")
    @TableId(type = IdType.AUTO)
    private Long id;
    /** 类型名称，如「步枪」「手套」「贴纸」 */
    @Schema(description = "类型名称，如「步枪」「手套」「贴纸」")
    private String typeName;
    /** 类型创建时间 */
    @Schema(description = "类型创建时间")
    private LocalDateTime createTime;
    /** 类型最后更新时间 */
    @Schema(description = "类型最后更新时间")
    private LocalDateTime updateTime;
}
