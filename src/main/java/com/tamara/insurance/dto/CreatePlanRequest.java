package com.tamara.insurance.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreatePlanRequest(

        @NotBlank(message = "policyNumber is required")
        @Pattern(regexp = "[A-Za-z0-9\\-]{4,64}", message = "policyNumber must be 4-64 alphanumeric characters")
        String policyNumber,

        @NotBlank(message = "category is required")
        String category,

        @NotNull(message = "premiumAmount is required")
        @DecimalMin(value = "0.01", message = "premiumAmount must be greater than zero")
        @Digits(integer = 12, fraction = 2, message = "premiumAmount must have at most 2 decimal places")
        BigDecimal premiumAmount,

        @NotNull(message = "installmentCount is required")
        @Min(value = 1, message = "installmentCount must be at least 1")
        @Max(value = 12, message = "installmentCount cannot exceed 12")
        Integer installmentCount,

        @NotNull(message = "startDate is required")
        LocalDate startDate,

        String promoCode
) { }
