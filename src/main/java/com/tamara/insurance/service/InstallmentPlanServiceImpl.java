package com.tamara.insurance.service;

import com.tamara.insurance.dto.CreatePlanRequest;
import com.tamara.insurance.dto.InstallmentDto;
import com.tamara.insurance.dto.PlanResponse;
import com.tamara.insurance.dto.SummaryResponse;
import com.tamara.insurance.exception.BusinessRuleViolationException;
import com.tamara.insurance.exception.InvalidPromoCodeException;
import com.tamara.insurance.exception.NotFoundException;
import com.tamara.insurance.model.*;
import com.tamara.insurance.repository.InstallmentPlanRepository;
import com.tamara.insurance.repository.PromoCodeRepository;
import com.tamara.insurance.util.PlanMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class InstallmentPlanServiceImpl implements InstallmentPlanService {

    private final InstallmentPlanRepository planRepository;
    private final PromoCodeRepository promoCodeRepository;
    private final InstallmentCalculator calculator;

    @Value("${app.installment.min-premium:100.00}")
    private BigDecimal minPremium;

    public InstallmentPlanServiceImpl(InstallmentPlanRepository planRepository,
                                      PromoCodeRepository promoCodeRepository,
                                      InstallmentCalculator calculator) {
        this.planRepository = planRepository;
        this.promoCodeRepository = promoCodeRepository;
        this.calculator = calculator;
    }

    @Override
    public PlanResponse createPlan(CreatePlanRequest request) {
        validateBusinessRules(request);

        InsuranceCategory category = InsuranceCategory.valueOf(request.category().trim().toUpperCase());
        BigDecimal premium = calculator.scale(request.premiumAmount());

        // 1. Processing fee by category
        BigDecimal processingFee = calculator.percentOf(premium, category.getProcessingFeePercent());
        BigDecimal promoDiscount = BigDecimal.ZERO;
        String appliedPromo = null;

        // 2. Promotional campaign may reduce the processing fee
        if (request.promoCode() != null && !request.promoCode().isBlank()) {
            PromoCode promo = resolvePromoCode(request.promoCode().trim(), request.startDate());
            promoDiscount = calculator.percentOf(processingFee, promo.getDiscountPercent());
            appliedPromo = promo.getCode();
        }
        BigDecimal finalProcessingFee = processingFee.subtract(promoDiscount);

        // 3. Total payable = premium + (discounted) processing fee
        BigDecimal totalPayable = calculator.scale(premium.add(finalProcessingFee));

        // 4. High-risk categories require a minimum upfront percentage
        BigDecimal upfront = BigDecimal.ZERO;
        BigDecimal remaining = totalPayable;
        if (category.isHighRisk()) {
            upfront = calculator.minimumUpfront(totalPayable, category.getMinUpfrontPercent());
            remaining = totalPayable.subtract(upfront);
        }

        // 5. Equal installments, exact totals after rounding, calendar-month scheduling
        int count = request.installmentCount();
        List<BigDecimal> amounts = calculator.splitEqually(remaining, count);
        List<LocalDate> dueDates = calculator.monthlySchedule(request.startDate(), count);

        InstallmentPlan plan = new InstallmentPlan();
        plan.setPolicyNumber(request.policyNumber());
        plan.setCategory(category);
        plan.setPremiumAmount(premium);
        plan.setProcessingFee(finalProcessingFee);
        plan.setTotalPayable(totalPayable);
        plan.setUpfrontAmount(upfront);
        plan.setInstallmentCount(count);
        plan.setPlanStartDate(request.startDate());
        plan.setPromoCode(appliedPromo);
        plan.setStatus(PlanStatus.ACTIVE);

        for (int i = 0; i < count; i++) {
            plan.addInstallment(new Installment(i + 1, amounts.get(i), dueDates.get(i)));
        }

        InstallmentPlan saved = planRepository.save(plan);
        return PlanMapper.toResponse(saved, category.getProcessingFeePercent(), processingFee, promoDiscount);
    }

    @Override
    @Transactional(readOnly = true)
    public PlanResponse getPlan(Long id) {
        InstallmentPlan plan = planRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Installment plan not found: " + id));
        InsuranceCategory category = plan.getCategory();
        BigDecimal grossFee = calculator.percentOf(plan.getPremiumAmount(), category.getProcessingFeePercent());
        BigDecimal promoDiscount = grossFee.subtract(plan.getProcessingFee()).max(BigDecimal.ZERO);
        return PlanMapper.toResponse(plan, category.getProcessingFeePercent(), grossFee, promoDiscount);
    }

    @Override
    @Transactional(readOnly = true)
    public SummaryResponse getContractSummary(Long id) {
        InstallmentPlan plan = planRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Installment plan not found: " + id));

        BigDecimal monthly = plan.getInstallments().isEmpty()
                ? BigDecimal.ZERO
                : plan.getInstallments().get(0).getAmount();

        StringBuilder sb = new StringBuilder()
                .append("Repayment Contract Summary — Policy ").append(plan.getPolicyNumber()).append(". ")
                .append("The insured has elected to pay the ").append(plan.getCategory().getDisplayName())
                .append(" insurance premium of ").append(plan.getPremiumAmount().toPlainString())
                .append(" in ").append(plan.getInstallmentCount()).append(" monthly installment(s)");

        if (plan.getUpfrontAmount().compareTo(BigDecimal.ZERO) > 0) {
            sb.append(", preceded by an upfront payment of ").append(plan.getUpfrontAmount().toPlainString());
        }
        sb.append(". ");

        if (plan.getPromoCode() != null) {
            sb.append("Promotional code ").append(plan.getPromoCode())
              .append(" was applied, reducing the processing fee. ");
        }
        sb.append("The total payable amount is ").append(plan.getTotalPayable().toPlainString())
          .append(", inclusive of a processing fee of ").append(plan.getProcessingFee().toPlainString())
          .append(". Each installment of approximately ").append(monthly.toPlainString())
          .append(" falls due on the same calendar day of each consecutive month, beginning ")
          .append(plan.getInstallments().isEmpty() ? plan.getPlanStartDate()
                  : plan.getInstallments().get(0).getDueDate())
          .append(" and concluding ")
          .append(plan.getInstallments().isEmpty() ? plan.getPlanStartDate()
                  : plan.getInstallments().get(plan.getInstallments().size() - 1).getDueDate())
          .append(". The sum of all installments equals the total payable exactly, with any rounding "
                  + "residue allocated to the earliest installments.");

        return new SummaryResponse(plan.getId(), sb.toString());
    }

    // --- helpers ---

    private void validateBusinessRules(CreatePlanRequest request) {
        if (!InsuranceCategory.isValid(request.category())) {
            throw new BusinessRuleViolationException(
                    "Unknown insurance category: '" + request.category()
                    + "'. Valid values: " + List.of(InsuranceCategory.values()));
        }
        if (request.premiumAmount().compareTo(minPremium) < 0) {
            throw new BusinessRuleViolationException(
                    "premiumAmount must be at least " + minPremium.toPlainString());
        }
        if (request.startDate().isBefore(LocalDate.now())) {
            throw new BusinessRuleViolationException("startDate cannot be in the past");
        }
        if (request.startDate().isAfter(LocalDate.now().plusYears(1))) {
            throw new BusinessRuleViolationException("startDate cannot be more than 1 year in the future");
        }
        planRepository.findByPolicyNumber(request.policyNumber())
                .filter(p -> p.getStatus() == PlanStatus.ACTIVE)
                .ifPresent(p -> {
                    throw new BusinessRuleViolationException(
                            "An active plan already exists for policy " + request.policyNumber());
                });
    }

    private PromoCode resolvePromoCode(String code, LocalDate onDate) {
        Optional<PromoCode> promo = promoCodeRepository.findByCodeIgnoreCase(code);
        if (promo.isEmpty()) {
            throw new InvalidPromoCodeException("Promo code not found: " + code);
        }
        PromoCode p = promo.get();
        if (!p.isUsableOn(onDate)) {
            throw new InvalidPromoCodeException(
                    "Promo code '" + code + "' is expired or not yet valid "
                    + "(valid " + p.getValidFrom() + " to " + p.getValidTo() + ")");
        }
        return p;
    }
}
