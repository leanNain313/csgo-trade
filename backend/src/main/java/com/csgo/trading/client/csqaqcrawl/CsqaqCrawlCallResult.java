package com.csgo.trading.client.csqaqcrawl;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 爬取服务 HTTP 响应摘要。健康检查只看业务码；K 线接口同时带解析后的点。
 */
@Data
public class CsqaqCrawlCallResult {
    /** 业务码，200 表示成功 */
    private int code;
    /** 响应说明 */
    private String message;
    /** data.points 条数；健康检查等无点数接口为 0 */
    private int pointCount;
    /** 解析后的 K 线点，没有点时为空列表 */
    private List<CsqaqKlinePoint> points = new ArrayList<>();
}
