package com.tamara.insurance.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "installment_plans")
public class InstallmentPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 64)
    private String policyNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private InsuranceCategory category;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal premiumAmount;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal processingFee;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal totalPayable;

    @Column(name = "upfront_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal upfrontAmount;

    @Column(nullable = false)
    private Integer installmentCount;

    @Column(nullable = false)
    private LocalDate planStartDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PlanStatus status = PlanStatus.ACTIVE;

    private String promoCode;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequence ASC")
    private List<Installment> installments = new ArrayList<>();

    public InstallmentPlan() { }

    public void addInstallment(Installment installment) {
        installment.setPlan(this);
        this.installments.add(installment);
    }

    // --- Getters / Setters ---
    public Long getId() { return id; }
    public String getPolicyNumber() { return policyNumber; }
    public void setPolicyNumber(String policyNumber) { this.policyNumber = policyNumber; }
    public InsuranceCategory getCategory() { return category; }
    public void setCategory(InsuranceCategory category) { this.category = category; }
    public BigDecimal getPremiumAmount() { return premiumAmount; }
    public void setPremiumAmount(BigDecimal premiumAmount) { this.premiumAmount = premiumAmount; }
    public BigDecimal getProcessingFee() { return processingFee; }
    public void setProcessingFee(BigDecimal processingFee) { this.processingFee = processingFee; }
    public BigDecimal getTotalPayable() { return totalPayable; }
    public void setTotalPayable(BigDecimal totalPayable) { this.totalPayable = totalPayable; }
    public BigDecimal getUpfrontAmount() { return upfrontAmount; }
    public void setUpfrontAmount(BigDecimal upfrontAmount) { this.upfrontAmount = upfrontAmount; }
    public Integer getInstallmentCount() { return installmentCount; }
    public void setInstallmentCount(Integer installmentCount) { this.installmentCount = installmentCount; }
    public LocalDate getPlanStartDate() { return planStartDate; }
    public void setPlanStartDate(LocalDate planStartDate) { this.planStartDate = planStartDate; }
    public PlanStatus getStatus() { return status; }
    public void setStatus(PlanStatus status) { this.status = status; }
    public String getPromoCode() { return promoCode; }
    public void setPromoCode(String promoCode) { this.promoCode = promoCode; }
    public List<Installment> getInstallments() { return installments; }
}
