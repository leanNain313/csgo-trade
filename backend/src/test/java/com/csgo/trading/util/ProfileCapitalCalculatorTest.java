package com.csgo.trading.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ProfileCapitalCalculatorTest {
    @Test
    void remainingSubtractsRealizedLossAndCostThenTotalAddsMarketValue() {
        ProfileCapitalCalculator.Figures figures = ProfileCapitalCalculator.calculate(
                new BigDecimal("26420.00"),
                new BigDecimal("18237.41"),
                new BigDecimal("13035.17"),
                new BigDecimal("17556.41"),
                new BigDecimal("14000.00"));
        assertThat(figures.loss()).isEqualByComparingTo("5202.24");
        assertThat(figures.remainingPrincipal()).isEqualByComparingTo("3661.35");
        assertThat(figures.totalAmount()).isEqualByComparingTo("17661.35");
    }

    @Test
    void netProfitDoesNotIncreaseRemainingPrincipal() {
        ProfileCapitalCalculator.Figures figures = ProfileCapitalCalculator.calculate(
                new BigDecimal("1000"),
                new BigDecimal("100"),
                new BigDecimal("300"),
                new BigDecimal("400"),
                new BigDecimal("450"));
        assertThat(figures.loss()).isEqualByComparingTo("0.00");
        assertThat(figures.remainingPrincipal()).isEqualByComparingTo("600.00");
        assertThat(figures.totalAmount()).isEqualByComparingTo("1050.00");
    }

    @Test
    void nullAmountsCountAsZero() {
        ProfileCapitalCalculator.Figures figures = ProfileCapitalCalculator.calculate(
                null, null, null, null, null);
        assertThat(figures.principal()).isEqualByComparingTo("0.00");
        assertThat(figures.remainingPrincipal()).isEqualByComparingTo("0.00");
        assertThat(figures.totalAmount()).isEqualByComparingTo("0.00");
    }
}
