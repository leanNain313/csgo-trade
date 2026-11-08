package com.csgo.trading.constant;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import lombok.Getter;

import java.util.List;

/**
 * 内置开放接口目录。
 * <p>
 * 路径必须和 {@link com.csgo.trading.controller.openapi.OpenApiController} 的映射一致，
 * 启动时按路径补齐接口表。已有记录的开放状态、限流和文档不会在这里被覆盖。
 * </p>
 */
public final class OpenApiCatalog {
    private OpenApiCatalog() {
    }

    /**
     * 返回内置接口。每次调用都是同一批不可变定义。
     * @return 按文档顺序排列的接口
     */
    public static List<Seed> seeds() {
        return List.of(
                seed("/api/open/broad-market/kline", "GET", "查询大盘 K 线",
                        "按日期闭区间查询已入库的 CSQAQ 大盘 K 线",
                        broadDescription(),
                        params(
                                param("startDate", "string", true, "开始日期，格式 yyyy-MM-dd，含当天"),
                                param("endDate", "string", true, "结束日期，格式 yyyy-MM-dd，含当天"),
                                param("period", "string", true, "K 线类型：1hour、4hour、1day、7day")),
                        broadResponse(),
                        10),
                seed("/api/open/item-kline", "GET", "获取单品 K 线",
                        "按 goodId 和日期闭区间查询已入库的单品 K 线",
                        itemDescription(),
                        params(
                                param("goodId", "integer", true, "饰品 good_id，必须已在饰品目录中"),
                                param("startDate", "string", true, "开始日期，格式 yyyy-MM-dd，含当天"),
                                param("endDate", "string", true, "结束日期，格式 yyyy-MM-dd，含当天"),
                                param("period", "string", true, "K 线类型：1hour、4hour、1day、1week")),
                        itemResponse(),
                        20),
                seed("/api/open/market-items", "GET", "获取饰品目录",
                        "分页查询启用中的饰品目录",
                        catalogDescription(),
                        params(
                                param("current", "integer", false, "页码，从 1 开始，默认 1"),
                                param("size", "integer", false, "每页条数，默认 20，最大 100"),
                                param("keyword", "string", false, "名称关键字，可空")),
                        catalogResponse(),
                        30),
                seed("/api/open/docs", "GET", "获取开放接口文档",
                        "返回当前开放接口的调用说明、参数和限流",
                        docsDescription(),
                        params(),
                        docsResponse(),
                        40));
    }

    /**
     * 组装一条目录定义。
     * @param path 唯一路径
     * @param httpMethod HTTP 方法
     * @param name 接口名称
     * @param summary 一句话说明
     * @param description 接口说明
     * @param paramDoc 参数 JSON
     * @param responseDoc 响应说明
     * @param sortOrder 排序
     * @return 目录项
     */
    private static Seed seed(String path, String httpMethod, String name, String summary, String description,
                             String paramDoc, String responseDoc, int sortOrder) {
        return new Seed(path, httpMethod, name, summary, description, paramDoc, responseDoc, sortOrder);
    }

    /**
     * 查询参数。位置固定为 query。
     * @param name 参数名
     * @param type 类型
     * @param required 是否必填
     * @param description 说明
     * @return 参数定义
     */
    private static Param param(String name, String type, boolean required, String description) {
        return new Param(name, "query", type, required, description);
    }

    /**
     * 把参数收成 JSON 数组字符串，键顺序固定，便于入库和文档展示。
     * @param items 参数，可空
     * @return JSON 数组
     */
    private static String params(Param... items) {
        JSONArray array = new JSONArray();
        if (items != null) {
            for (Param item : items) {
                JSONObject row = new JSONObject(true);
                row.set("name", item.name());
                row.set("in", item.in());
                row.set("type", item.type());
                row.set("required", item.required());
                row.set("description", item.description());
                array.add(row);
            }
        }
        return array.toString();
    }

    /**
     * 大盘 K 线的调用说明。
     * @return 说明正文
     */
    private static String broadDescription() {
        return "按日期闭区间查询已入库的 CSQAQ 大盘 K 线，供外部系统绘制指数蜡烛图。\n"
                + "不开放 SteamDT，也不接收 source 参数。起止日期都含当天。\n"
                + "单次最多返回 open-api.max-points 根（默认 2000），超出则拒绝，不会截断。\n"
                + "示例：GET /api/open/broad-market/kline?startDate=2026-01-01&endDate=2026-01-07&period=1day";
    }

    /**
     * 大盘 K 线的响应说明。
     * @return 响应说明
     */
    private static String broadResponse() {
        return "统一响应为 Result。成功时 code=200，message=success，data 为 K 线数组。\n"
                + "每个点包含 time（毫秒时间戳）、open、close、high、low、volume（可空）、turnover（可空）。\n"
                + "周期只接受 1hour、4hour、1day、7day。起止日期颠倒、周期不支持或根数超限时业务失败。";
    }

    /**
     * 单品 K 线的调用说明。
     * @return 说明正文
     */
    private static String itemDescription() {
        return "按 goodId 查询已分表落库的单品 K 线，不会在请求里触发爬取。\n"
                + "目录中不存在的 goodId 会失败。起止日期都含当天。\n"
                + "单次最多返回 open-api.max-points 根（默认 2000），超出则拒绝，不会截断。\n"
                + "示例：GET /api/open/item-kline?goodId=1&startDate=2026-01-01&endDate=2026-01-07&period=1day";
    }

    /**
     * 单品 K 线的响应说明。
     * @return 响应说明
     */
    private static String itemResponse() {
        return "成功时 data 为 K 线数组，字段与大盘 K 线相同：time、open、close、high、low、volume、turnover。\n"
                + "周期只接受 1hour、4hour、1day、1week。goodId 必须是目录中已有的饰品。\n"
                + "饰品不存在、未指定周期或根数超限时业务失败。";
    }

    /**
     * 饰品目录的调用说明。
     * @return 说明正文
     */
    private static String catalogDescription() {
        return "分页返回启用中的饰品公开字段，供调用方拿到 goodId 后再查单品 K 线。\n"
                + "不含用户持仓和成本。keyword 按名称模糊匹配，可空。\n"
                + "示例：GET /api/open/market-items?current=1&size=20&keyword=AK-47";
    }

    /**
     * 饰品目录的响应说明。
     * @return 响应说明
     */
    private static String catalogResponse() {
        return "成功时 data 为分页对象，包含 records、total、current、size、pages。\n"
                + "records 每项包含 goodId、name、marketHashName、imageUrl、categoryL1Name、categoryL2Name、wearLevel。\n"
                + "不含目录内部主键、启用状态和用户持仓成本。每页最大 100 条。";
    }

    /**
     * 开放文档接口的调用说明。
     * @return 说明正文
     */
    private static String docsDescription() {
        return "返回当前仍处于开放状态的接口说明。关闭的接口不会出现。\n"
                + "本接口本身也受开放状态和限流约束。无查询参数。\n"
                + "示例：GET /api/open/docs";
    }

    /**
     * 开放文档接口的响应说明。
     * @return 响应说明
     */
    private static String docsResponse() {
        return "成功时 data 包含 headerName（令牌请求头）、authNote（鉴权与限流说明）和 apis。\n"
                + "apis 只含当前开放的接口。每项包含 path、httpMethod、name、summary、description、params、responseDoc、rateLimitPerMinute。\n"
                + "params 每项包含 name、in、type、required、description。";
    }

    /**
     * 一条内置开放接口。字段与接口表可写入的文档列对应。
     */
    @Getter
    public static final class Seed {
        /** 唯一路径 */
        private final String path;
        /** HTTP 方法 */
        private final String httpMethod;
        /** 接口名称 */
        private final String name;
        /** 一句话说明 */
        private final String summary;
        /** 接口说明 */
        private final String description;
        /** 参数 JSON */
        private final String paramDoc;
        /** 响应说明 */
        private final String responseDoc;
        /** 排序 */
        private final int sortOrder;

        private Seed(String path, String httpMethod, String name, String summary, String description,
                     String paramDoc, String responseDoc, int sortOrder) {
            this.path = path;
            this.httpMethod = httpMethod;
            this.name = name;
            this.summary = summary;
            this.description = description;
            this.paramDoc = paramDoc;
            this.responseDoc = responseDoc;
            this.sortOrder = sortOrder;
        }
    }

    /**
     * 目录内部的查询参数。
     * @param name 参数名
     * @param in 位置
     * @param type 类型
     * @param required 是否必填
     * @param description 说明
     */
    private record Param(String name, String in, String type, boolean required, String description) {
    }
}
