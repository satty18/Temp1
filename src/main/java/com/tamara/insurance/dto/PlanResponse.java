package com.tamara.insurance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PlanResponse(
        Long id,
        String policyNumber,
        String category,
        BigDecimal premiumAmount,
        BigDecimal processingFeePercent,
        BigDecimal processingFee,
        String promoCode,
        BigDecimal promoDiscount,
        BigDecimal totalPayable,
        BigDecimal upfrontAmount,
        Integer installmentCount,
        LocalDate startDate,
        LocalDate endDate,
        String status,
        List<InstallmentDto> schedule
) { }
