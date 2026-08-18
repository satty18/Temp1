package com.tamara.insurance.util;

import com.tamara.insurance.dto.InstallmentDto;
import com.tamara.insurance.dto.PlanResponse;
import com.tamara.insurance.model.Installment;
import com.tamara.insurance.model.InstallmentPlan;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class PlanMapper {

    private PlanMapper() { }

    public static PlanResponse toResponse(InstallmentPlan plan, BigDecimal feePercent,
                                          BigDecimal grossFee, BigDecimal promoDiscount) {
        List<InstallmentDto> schedule = plan.getInstallments().stream()
                .map(PlanMapper::toDto)
                .toList();

        LocalDate endDate = plan.getInstallments().isEmpty()
                ? plan.getPlanStartDate()
                : plan.getInstallments().get(plan.getInstallments().size() - 1).getDueDate();

        return new PlanResponse(
                plan.getId(),
                plan.getPolicyNumber(),
                plan.getCategory().name(),
                plan.getPremiumAmount(),
                feePercent,
                plan.getProcessingFee(),
                plan.getPromoCode(),
                promoDiscount,
                plan.getTotalPayable(),
                plan.getUpfrontAmount(),
                plan.getInstallmentCount(),
                plan.getPlanStartDate(),
                endDate,
                plan.getStatus().name(),
                schedule
        );
    }

    private static InstallmentDto toDto(Installment installment) {
        return new InstallmentDto(
                installment.getSequence(),
                installment.getAmount(),
                installment.getDueDate(),
                installment.getStatus().name()
        );
    }
}
