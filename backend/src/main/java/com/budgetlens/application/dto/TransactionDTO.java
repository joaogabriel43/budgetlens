package com.budgetlens.application.dto;

import com.budgetlens.domain.model.Transaction;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO de saída dos parsers — representa uma transação parseada antes de ser salva.
 */
public record TransactionDTO(
        LocalDate date,
        String description,
        BigDecimal amount,
        Transaction.Type transactionType,
        String rawText
) {}
