package com.csgo.trading.dto.market;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 管理员按日期区间同步 SteamDT 大盘 K 线的请求体。
 * <p>
 * 只作用于 SteamDT。周期取 {@code 1hour}、{@code 1day}、{@code 1week}。起止日期都含当天。
 * </p>
 */
@Data
@Schema(description = "管理员按日期区间同步 SteamDT 大盘 K 线的请求体")
public class BroadMarketKlineSyncDTO {
    /** K 线周期：1hour 时 K、1day 日 K、1week 周 K */
    @Schema(description = "K 线周期：1hour 时 K、1day 日 K、1week 周 K", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请选择 K 线周期")
    private String period;
    /** 起始日期（含） */
    @Schema(description = "起始日期（含）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择开始日期")
    private LocalDate startDate;
    /** 结束日期（含） */
    @Schema(description = "结束日期（含）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "请选择结束日期")
    private LocalDate endDate;
}
