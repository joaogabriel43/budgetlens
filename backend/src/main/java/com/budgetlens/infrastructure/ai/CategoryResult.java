package com.budgetlens.infrastructure.ai;

import com.budgetlens.domain.model.TransactionCategory;

import java.math.BigDecimal;

/**
 * Resultado da categorização — encapsula a categoria encontrada, a confiança e a origem.
 */
public record CategoryResult(
        String categoryName,
        BigDecimal confidenceScore,
        TransactionCategory.Source source
) {
    public static CategoryResult fromAI(String categoryName) {
        return new CategoryResult(categoryName, BigDecimal.ONE, TransactionCategory.Source.AI);
    }

    public static CategoryResult fromCache(String categoryName) {
        return new CategoryResult(categoryName, BigDecimal.ONE, TransactionCategory.Source.AI_CACHED);
    }

    public static CategoryResult fallback() {
        return new CategoryResult("Outros", BigDecimal.ZERO, TransactionCategory.Source.AI);
    }
}
