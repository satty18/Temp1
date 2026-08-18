package com.tamara.insurance.model;

import java.math.BigDecimal;
import java.util.Arrays;

/**
 * Insurance categories with their processing charge profile.
 * High-risk categories require a minimum upfront payment percentage.
 */
public enum InsuranceCategory {

    HEALTH("Health", new BigDecimal("5.50"), false, BigDecimal.ZERO),
    AUTO("Auto", new BigDecimal("6.50"), false, BigDecimal.ZERO),
    LIFE("Life", new BigDecimal("4.00"), false, BigDecimal.ZERO),
    TRAVEL("Travel", new BigDecimal("7.00"), false, BigDecimal.ZERO),
    MARINE("Marine Cargo", new BigDecimal("9.00"), true, new BigDecimal("25.00")),
    AVIATION("Aviation", new BigDecimal("10.00"), true, new BigDecimal("30.00"));

    private final String displayName;
    private final BigDecimal processingFeePercent;
    private final boolean highRisk;
    private final BigDecimal minUpfrontPercent;

    InsuranceCategory(String displayName, BigDecimal processingFeePercent,
                      boolean highRisk, BigDecimal minUpfrontPercent) {
        this.displayName = displayName;
        this.processingFeePercent = processingFeePercent;
        this.highRisk = highRisk;
        this.minUpfrontPercent = minUpfrontPercent;
    }

    public String getDisplayName() { return displayName; }
    public BigDecimal getProcessingFeePercent() { return processingFeePercent; }
    public boolean isHighRisk() { return highRisk; }
    public BigDecimal getMinUpfrontPercent() { return minUpfrontPercent; }

    public static boolean isValid(String value) {
        return Arrays.stream(values()).anyMatch(c -> c.name().equalsIgnoreCase(value));
    }
}
