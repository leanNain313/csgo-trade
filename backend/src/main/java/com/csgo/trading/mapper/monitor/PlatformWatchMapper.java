package com.csgo.trading.mapper.monitor;

import com.csgo.trading.vo.monitor.PlatformWatchItemVO;
import com.csgo.trading.vo.monitor.PlatformWatchUserVO;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 平台关注列表查询。数据来自 item_monitor 按 good_id 去重，并联 market_item 取分类。
 */
public interface PlatformWatchMapper {

    /**
     * 查询去重后的关注饰品。
     * @param userId 用户，可空
     * @param keyword 名称关键字，可空
     * @param categoryIds 已展开的分类 ID，空表示不限。命中自身或下级即算，多个分类为或
     * @return 饰品列表
     */
    List<PlatformWatchItemVO> list(@Param("userId") Long userId,
                                    @Param("keyword") String keyword,
                                    @Param("categoryIds") List<Long> categoryIds);

    /**
     * 有关注记录的用户。
     * @return 用户列表
     */
    List<PlatformWatchUserVO> listUsers();

    /**
     * 平台当前关注的全部 good_id。
     * @return good_id 列表
     */
    List<Integer> listGoodIds();
}
