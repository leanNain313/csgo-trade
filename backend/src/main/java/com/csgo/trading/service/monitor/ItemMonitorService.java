package com.csgo.trading.service.monitor;

import com.csgo.trading.dto.monitor.ItemMonitorImportDTO;
import com.csgo.trading.dto.monitor.ItemMonitorSaveDTO;
import com.csgo.trading.dto.monitor.ItemMonitorSortDTO;
import com.csgo.trading.dto.monitor.ItemMonitorUpdateDTO;
import com.csgo.trading.vo.monitor.ItemMonitorImportVO;
import com.csgo.trading.vo.monitor.ItemMonitorVO;

import java.util.List;

/**
 * 饰品监控记录服务。
 * <p>
 * 维护用户在某个分组里关注的饰品。饰品核心信息在加入时从市场目录拷贝。
 * 查询、新增、修改、删除都限定为当前登录用户自己的数据。
 * 平台关注走单独方法，归属固定为平台，不进入用户分组。
 * 删除关注只删监控记录，不删除已入库的 K 线。
 * </p>
 */
public interface ItemMonitorService {
    /**
     * 查询当前用户在指定分组下的监控饰品，供分组标签页内的列表展示。
     * 先确认分组属于当前用户，再按用户和分组过滤，避免只凭分组 ID 读到他人数据。
     * 返回前从市价缓存填充当前市场价，未命中时回源第三方并写入缓存。
     * @param groupId 分组主键
     * @return 该分组下的监控饰品；分组为空时返回空列表
     * @throws RuntimeException 未登录；分组不存在或无权操作
     */
    List<ItemMonitorVO> listByGroup(Long groupId);

    /**
     * 把一件市场目录饰品加入当前用户的某个分组。
     * 从启用中的 {@code market_item} 拷贝 goodId、中文名、英文名、图片和磨损后落库。
     * 同一用户在同一分组内不能重复添加同一个 goodId。
     * 该饰品还没有时 K 时全量同步，已经有时 K 时只做差量同步。
     * @param dto 目标分组、饰品 goodId、可选备注
     * @return 新建后的监控视图
     * @throws RuntimeException 未登录；分组不存在或无权操作；饰品不在目录中或已停用；该分组已添加过此饰品
     */
    ItemMonitorVO create(ItemMonitorSaveDTO dto);

    /**
     * 把当前用户持有中的库存饰品导入指定分组。
     * 只接受本人未售出库存里的 goodId；目录快照规则与单条加入相同。
     * 分组中已有的饰品跳过，不重复插入。
     * @param dto 目标分组和待导入的 goodId 列表
     * @return 新加入数量与跳过数量
     * @throws RuntimeException 未登录；分组不存在或无权操作；饰品不在本人库存中；饰品不在目录中或已停用
     */
    ItemMonitorImportVO importFromInventory(ItemMonitorImportDTO dto);

    /**
     * 修改当前用户某条监控记录的备注。
     * 不改动从目录拷贝的饰品快照。
     * @param dto 监控记录 ID 与新备注
     * @throws RuntimeException 未登录；监控饰品不存在或无权操作
     */
    void update(ItemMonitorUpdateDTO dto);

    /**
     * 按拖动后的顺序重写当前分组的展示顺序。
     * {@code ids} 必须正好是该分组的全部监控记录，靠前的 sort_order 更小。
     * @param dto 分组和拖动后的记录 ID
     * @throws RuntimeException 未登录；分组不存在或无权操作；顺序与当前分组饰品不一致
     */
    void sort(ItemMonitorSortDTO dto);

    /**
     * 平台把一件目录饰品加入自己的关注。
     * 记录归平台分组，不出现在普通用户的监控标签里。
     * 库里已有该饰品时 K 则差量同步，没有才全量同步。
     * @param goodId 饰品 good_id
     * @throws RuntimeException 非管理员；饰品不在目录中或已停用；平台已关注该饰品
     */
    void addPlatform(Integer goodId);

    /**
     * 取消平台对一件饰品的关注。
     * 只删除平台自己的监控记录，用户的关注和已入库 K 线都保留。
     * @param goodId 饰品 good_id
     * @throws RuntimeException 非管理员；平台未关注该饰品
     */
    void removePlatform(Integer goodId);

    /**
     * 取消当前用户对某件饰品的监控。
     * 只删除这条关注记录，不删除各磨损分表中的 K 线。
     * @param id 监控记录主键
     * @throws RuntimeException 未登录；监控饰品不存在或无权操作
     */
    void delete(Long id);
}
