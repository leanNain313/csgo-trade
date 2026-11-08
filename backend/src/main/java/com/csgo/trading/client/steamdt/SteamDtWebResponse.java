package com.csgo.trading.client.steamdt;

import com.fasterxml.jackson.databind.JsonNode;

/** SteamDT 网页统计接口的规范化响应。 */
public record SteamDtWebResponse(int httpStatus, String body, JsonNode data) {
}
