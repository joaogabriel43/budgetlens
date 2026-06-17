package com.budgetlens.application.dto;

import com.budgetlens.domain.model.Statement;

import java.util.UUID;

/**
 * Resposta do endpoint GET /api/statements/{id}/status.
 */
public record StatementStatusResponse(
        UUID statementId,
        String statementStatus,
        String batchStatus,
        Long jobExecutionId,
        int totalTransactions,
        int categorizedTransactions
) {
    public static StatementStatusResponse ofStatement(UUID statementId, Statement.Status status,
                                                      int total, int categorized) {
        return new StatementStatusResponse(statementId, status.name(), null, null, total, categorized);
    }
}
