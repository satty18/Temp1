package com.tamara.insurance.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "promo_codes")
public class PromoCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal discountPercent;

    @Column(nullable = false)
    private LocalDate validFrom;

    @Column(nullable = false)
    private LocalDate validTo;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    public PromoCode() { }

    public PromoCode(String code, BigDecimal discountPercent, LocalDate validFrom, LocalDate validTo) {
        this.code = code;
        this.discountPercent = discountPercent;
        this.validFrom = validFrom;
        this.validTo = validTo;
    }

    /** A promo code is usable only if flagged active and today falls within [validFrom, validTo]. */
    public boolean isUsableOn(LocalDate date) {
        return active && validFrom.compareTo(date) <= 0 && validTo.compareTo(date) >= 0;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public BigDecimal getDiscountPercent() { return discountPercent; }
    public LocalDate getValidFrom() { return validFrom; }
    public LocalDate getValidTo() { return validTo; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
