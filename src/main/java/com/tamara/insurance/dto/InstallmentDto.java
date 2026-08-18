package com.tamara.insurance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InstallmentDto(
        Integer sequence,
        BigDecimal amount,
        LocalDate dueDate,
        String status
) { }
