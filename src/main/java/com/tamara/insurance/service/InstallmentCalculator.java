package com.tamara.insurance.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure, side-effect-free money math for installment splitting and calendar scheduling.
 * Kept separate from persistence so it can be exhaustively unit tested.
 */
@Component
public class InstallmentCalculator {

    private static final int SCALE = 2;
    private static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    /**
     * Splits {@code total} into {@code parts} equal installments. Remainder cents
     * (caused by rounding) are distributed one cent at a time to the earliest
     * installments, so the parts always sum back to exactly {@code total}.
     */
    public List<BigDecimal> splitEqually(BigDecimal total, int parts) {
        if (parts <= 0) {
            throw new IllegalArgumentException("parts must be positive");
        }
        BigDecimal safeTotal = total.setScale(SCALE, ROUNDING);
        BigDecimal base = safeTotal.divide(BigDecimal.valueOf(parts), SCALE, ROUNDING);
        BigDecimal distributed = base.multiply(BigDecimal.valueOf(parts));

        List<BigDecimal> result = new ArrayList<>(parts);
        BigDecimal remainder = safeTotal.subtract(distributed); // at most (parts-1) cents

        for (int i = 0; i < parts; i++) {
            BigDecimal share = base;
            if (remainder.compareTo(BigDecimal.ONE.scaleByPowerOfTen(-SCALE)) >= 0) {
                share = share.add(BigDecimal.ONE.scaleByPowerOfTen(-SCALE)); // add 0.01
                remainder = remainder.subtract(BigDecimal.ONE.scaleByPowerOfTen(-SCALE));
            }
            result.add(share);
        }

        // Safety invariant: exact totals maintained after rounding.
        BigDecimal sum = result.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sum.compareTo(safeTotal) != 0) {
            throw new IllegalStateException("Installment split invariant violated: sum=" + sum + ", total=" + safeTotal);
        }
        return result;
    }

    /**
     * Generates monthly due dates anchored on {@code startDate}'s day-of-month.
     * Shorter months (February, non-leap 30-day months) are clamped to the last
     * valid day of that month — e.g. Jan 31 -> Feb 28/29, Feb 29 (leap) -> Mar 29.
     */
    public List<LocalDate> monthlySchedule(LocalDate startDate, int installments) {
        int anchorDay = startDate.getDayOfMonth();
        List<LocalDate> dates = new ArrayList<>(installments);
        for (int i = 1; i <= installments; i++) {
            LocalDate targetMonth = startDate.plusMonths(i);
            LocalDate candidate = targetMonth.withDayOfMonth(
                    Math.min(anchorDay, targetMonth.lengthOfMonth()));
            dates.add(candidate);
        }
        return dates;
    }

    /**
     * Minimum upfront payment for high-risk categories: a percentage of total payable,
     * never exceeding total, always exact to the cent.
     */
    public BigDecimal minimumUpfront(BigDecimal totalPayable, BigDecimal minUpfrontPercent) {
        BigDecimal upfront = totalPayable
                .multiply(minUpfrontPercent)
                .divide(new BigDecimal("100"), SCALE, ROUNDING);
        return upfront.min(totalPayable);
    }

    public BigDecimal percentOf(BigDecimal amount, BigDecimal percent) {
        return amount.multiply(percent)
                .divide(new BigDecimal("100"), SCALE, ROUNDING);
    }

    public BigDecimal scale(BigDecimal amount) {
        return amount.setScale(SCALE, ROUNDING);
    }
}
