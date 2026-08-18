package com.tamara.insurance.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InstallmentCalculatorTest {

    private final InstallmentCalculator calculator = new InstallmentCalculator();

    // --- Precision: exact totals after rounding ---

    @Test
    @DisplayName("100.00 split into 3 installments maintains exact total")
    void splitEqually_roundingRemainderDistributed() {
        List<BigDecimal> parts = calculator.splitEqually(new BigDecimal("100.00"), 3);
        assertThat(parts).hasSize(3);
        // base = 33.33, remainder = 0.01 -> first installment gets 33.34
        assertThat(parts.get(0)).isEqualByComparingTo("33.34");
        assertThat(parts.get(1)).isEqualByComparingTo("33.33");
        assertThat(parts.get(2)).isEqualByComparingTo("33.33");
        assertThat(sum(parts)).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("10.00 split into 12 installments maintains exact total")
    void splitEqually_twelveWaySplitExact() {
        List<BigDecimal> parts = calculator.splitEqually(new BigDecimal("10.00"), 12);
        assertThat(parts).hasSize(12);
        // base = 0.83, 0.04 remainder -> first 4 installments get 0.84
        assertThat(parts.stream().filter(p -> p.compareTo(new BigDecimal("0.84")) == 0).count()).isEqualTo(4);
        assertThat(sum(parts)).isEqualByComparingTo("10.00");
    }

    @Test
    @DisplayName("Even split has no remainder distribution")
    void splitEqually_evenSplit() {
        List<BigDecimal> parts = calculator.splitEqually(new BigDecimal("1200.00"), 12);
        parts.forEach(p -> assertThat(p).isEqualByComparingTo("100.00"));
        assertThat(sum(parts)).isEqualByComparingTo("1200.00");
    }

    @Test
    @DisplayName("Invalid part count is rejected")
    void splitEqually_rejectsNonPositiveParts() {
        assertThatThrownBy(() -> calculator.splitEqually(new BigDecimal("10.00"), 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- Calendar-month scheduling edge cases ---

    @Test
    @DisplayName("Jan 31 anchor clamps to Feb 28 in a non-leap year")
    void monthlySchedule_jan31_nonLeapFebruary() {
        List<LocalDate> dates = calculator.monthlySchedule(LocalDate.of(2025, 1, 31), 2);
        assertThat(dates).containsExactly(LocalDate.of(2025, 2, 28), LocalDate.of(2025, 3, 31));
    }

    @Test
    @DisplayName("Jan 31 anchor clamps to Feb 29 in a leap year")
    void monthlySchedule_jan31_leapFebruary() {
        List<LocalDate> dates = calculator.monthlySchedule(LocalDate.of(2028, 1, 31), 2);
        assertThat(dates).containsExactly(LocalDate.of(2028, 2, 29), LocalDate.of(2028, 3, 31));
    }

    @Test
    @DisplayName("Feb 29 leap-year anchor maps to Mar 29 and later months normally")
    void monthlySchedule_feb29_leapYearAnchor() {
        List<LocalDate> dates = calculator.monthlySchedule(LocalDate.of(2028, 2, 29), 3);
        assertThat(dates).containsExactly(
                LocalDate.of(2028, 3, 29),
                LocalDate.of(2028, 4, 29),
                LocalDate.of(2028, 5, 29));
    }

    @Test
    @DisplayName("Anchor day 15 is stable across all months")
    void monthlySchedule_stableMidMonthAnchor() {
        List<LocalDate> dates = calculator.monthlySchedule(LocalDate.of(2025, 6, 15), 6);
        assertThat(dates).containsExactly(
                LocalDate.of(2025, 7, 15), LocalDate.of(2025, 8, 15),
                LocalDate.of(2025, 9, 15), LocalDate.of(2025, 10, 15),
                LocalDate.of(2025, 11, 15), LocalDate.of(2025, 12, 15));
    }

    // --- Upfront percentage ---

    @Test
    void minimumUpfront_computesPercentage() {
        BigDecimal upfront = calculator.minimumUpfront(new BigDecimal("1000.00"), new BigDecimal("25.00"));
        assertThat(upfront).isEqualByComparingTo("250.00");
    }

    @Test
    void minimumUpfront_neverExceedsTotal() {
        BigDecimal upfront = calculator.minimumUpfront(new BigDecimal("100.00"), new BigDecimal("30.00"));
        assertThat(upfront).isEqualByComparingTo("30.00");
    }

    @Test
    void percentOf_scalesCorrectly() {
        assertThat(calculator.percentOf(new BigDecimal("1000.00"), new BigDecimal("5.50")))
                .isEqualByComparingTo("55.00");
    }

    private BigDecimal sum(List<BigDecimal> parts) {
        return parts.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
