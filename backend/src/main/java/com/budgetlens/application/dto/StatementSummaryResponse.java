package com.budgetlens.application.dto;

import java.math.BigDecimal;
import java.util.List;

public record StatementSummaryResponse(
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal balance,
        List<CategoryBreakdownDTO> categoryBreakdown,
        List<TopTransactionDTO> topTransactions
) {}
