package com.csgo.trading.service.openapi.impl;

import cn.hutool.core.util.StrUtil;
import com.csgo.trading.common.PageResult;
import com.csgo.trading.config.properties.OpenApiProperties;
import com.csgo.trading.service.item.MarketItemService;
import com.csgo.trading.service.market.BroadMarketService;
import com.csgo.trading.service.market.ItemKlineService;
import com.csgo.trading.service.openapi.OpenApiQueryService;
import com.csgo.trading.vo.item.MarketItemVO;
import com.csgo.trading.vo.market.BroadMarketKlinePointVO;
import com.csgo.trading.vo.openapi.OpenMarketItemVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * 开放平台只读查询实现。
 * <p>
 * 目录固定只取启用状态。K 线超限由底层服务拒绝，这里只传入配置中的最大根数。
 * </p>
 */
@Service
@RequiredArgsConstructor
public class OpenApiQueryServiceImpl implements OpenApiQueryService {
    private static final int ENABLED = 1;
    private static final long MAX_PAGE_SIZE = 100L;
    private final BroadMarketService broadMarketService;
    private final ItemKlineService itemKlineService;
    private final MarketItemService marketItemService;
    private final OpenApiProperties openApiProperties;

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BroadMarketKlinePointVO> broadKline(LocalDate startDate, LocalDate endDate, String period) {
        return broadMarketService.listCsqaqKlineByDate(startDate, endDate, period, openApiProperties.getMaxPoints());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BroadMarketKlinePointVO> itemKline(Integer goodId, LocalDate startDate, LocalDate endDate, String period) {
        return itemKlineService.listByDate(goodId, startDate, endDate, period, openApiProperties.getMaxPoints());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<OpenMarketItemVO> marketItems(Long current, Long size, String keyword) {
        long pageCurrent = current == null || current < 1 ? 1L : current;
        long pageSize = size == null || size < 1 ? 20L : Math.min(size, MAX_PAGE_SIZE);
        String text = StrUtil.trim(keyword);
        if (StrUtil.isBlank(text)) {
            text = null;
        }
        PageResult<MarketItemVO> page = marketItemService.page(pageCurrent, pageSize, text, null, ENABLED);
        List<MarketItemVO> source = page.getRecords() == null ? List.of() : page.getRecords();
        List<OpenMarketItemVO> records = source.stream().map(this::toOpenItem).toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 去掉目录内部主键和状态，只留开放字段。
     * @param source 站内目录视图
     * @return 开放视图
     */
    private OpenMarketItemVO toOpenItem(MarketItemVO source) {
        OpenMarketItemVO target = new OpenMarketItemVO();
        target.setGoodId(source.getGoodId());
        target.setName(source.getName());
        target.setMarketHashName(source.getMarketHashName());
        target.setImageUrl(source.getImageUrl());
        target.setCategoryL1Name(source.getCategoryL1Name());
        target.setCategoryL2Name(source.getCategoryL2Name());
        target.setWearLevel(source.getWearLevel());
        return target;
    }
}
