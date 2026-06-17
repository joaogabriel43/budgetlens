package com.budgetlens.application.dto;

import com.budgetlens.domain.model.Transaction;
import com.budgetlens.domain.model.TransactionCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        LocalDate date,
        String description,
        BigDecimal amount,
        Transaction.Type transactionType,
        UUID categoryId,
        String categoryName,
        String categoryColor,
        TransactionCategory.Source categorySource
) {}
