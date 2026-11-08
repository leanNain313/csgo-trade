package com.csgo.trading.service.monitor;

import com.csgo.trading.dto.monitor.ItemMonitorGroupSaveDTO;
import com.csgo.trading.dto.monitor.ItemMonitorGroupUpdateDTO;
import com.csgo.trading.vo.monitor.ItemMonitorGroupVO;

import java.util.List;

/**
 * 饰品监控分组服务。
 * <p>
 * 分组是用户个人关注列表的容器。所有读写都按当前登录用户的 {@code userId} 隔离，
 * 不能查看或改动其他用户的分组。
 * </p>
 */
public interface ItemMonitorGroupService {
    /**
     * 查询当前用户的全部分组，供前端渲染标签页。
     * 按排序值和主键升序返回，并附带每个分组下的监控饰品数量。
     * @return 当前用户的分组视图列表；没有分组时返回空列表
     * @throws RuntimeException 未登录
     */
    List<ItemMonitorGroupVO> listMine();

    /**
     * 为当前用户新建一个监控分组。
     * 名称去空格后在该用户下必须唯一；创建人 ID 从登录态写入。
     * @param dto 分组名称与备注
     * @return 新建后的分组视图，含数据库生成的主键
     * @throws RuntimeException 未登录；分组名称为空；分组名称已存在
     */
    ItemMonitorGroupVO create(ItemMonitorGroupSaveDTO dto);

    /**
     * 修改当前用户的分组名称或备注。
     * 只更新分组表，不回写监控饰品记录。
     * @param dto 分组 ID、新名称、新备注
     * @throws RuntimeException 未登录；分组不存在或无权操作；分组名称已存在
     */
    void update(ItemMonitorGroupUpdateDTO dto);

    /**
     * 删除当前用户的一个分组，并同时删除该分组下的监控饰品。已入库的 K 线保留。
     * @param id 分组主键
     * @throws RuntimeException 未登录；分组不存在或无权操作
     */
    void delete(Long id);
}
