package com.tamara.insurance.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "installments")
public class Installment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    @JsonIgnore
    private InstallmentPlan plan;

    @Column(nullable = false)
    private Integer sequence;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private InstallmentStatus status = InstallmentStatus.SCHEDULED;

    public Installment() { }

    public Installment(Integer sequence, BigDecimal amount, LocalDate dueDate) {
        this.sequence = sequence;
        this.amount = amount;
        this.dueDate = dueDate;
    }

    public Long getId() { return id; }
    public InstallmentPlan getPlan() { return plan; }
    public void setPlan(InstallmentPlan plan) { this.plan = plan; }
    public Integer getSequence() { return sequence; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getDueDate() { return dueDate; }
    public InstallmentStatus getStatus() { return status; }
    public void setStatus(InstallmentStatus status) { this.status = status; }
}
