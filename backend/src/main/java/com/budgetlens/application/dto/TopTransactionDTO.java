package com.budgetlens.application.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TopTransactionDTO(
        String description,
        BigDecimal amount,
        String categoryName,
        LocalDate date
) {}
