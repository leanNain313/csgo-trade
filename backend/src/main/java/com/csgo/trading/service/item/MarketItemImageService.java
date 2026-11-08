package com.csgo.trading.service.item;

import com.csgo.trading.entity.item.MarketItem;
import com.csgo.trading.vo.item.MarketItemVO;

import java.util.List;

/**
 * CSGO 饰品图片 URL 补全服务接口。
 * 目录导入时图片可能缺失，本服务按需调用 CSQAQ 详情接口拉取饰品展示图并回写数据库，带全局限流与失败缓存。
 */
public interface MarketItemImageService {

    /**
     * 确保指定饰品目录实体拥有有效的图片 URL。
     * 库中已有 URL 直接返回；缺失时调 CSQAQ 拉取并持久化，受全局限流与单 goodId 失败缓存约束。
     * @param item 饰品目录实体，须含 goodId
     * @return 图片 URL 字符串；无法获取时返回 null
     */
    String ensureImageUrl(MarketItem item);

    /**
     * 按悠悠有品 goodId 查询目录记录并补全图片 URL。
     * @param goodId 悠悠有品饰品唯一 ID
     * @return 图片 URL；目录记录不存在或拉取失败时返回 null
     */
    String ensureImageUrlByGoodId(Integer goodId);

    /**
     * 批量为饰品目录视图列表补全缺失的图片 URL，用于分页列表展示。
     * 单批最多拉取 5 张，遇全局限流则跳过剩余项。
     * @param items 待补全的饰品目录视图列表，原地设置 imageUrl 字段
     */
    void enrichImages(List<MarketItemVO> items);
}
