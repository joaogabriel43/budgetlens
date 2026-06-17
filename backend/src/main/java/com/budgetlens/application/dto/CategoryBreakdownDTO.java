package com.budgetlens.application.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CategoryBreakdownDTO(
        UUID categoryId,
        String categoryName,
        String categoryColor,
        BigDecimal total,
        double percentage,
        long transactionCount
) {}
