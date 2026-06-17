package com.budgetlens.application.dto;

import com.budgetlens.domain.model.Statement;

import java.util.UUID;

/**
 * Resposta do endpoint POST /api/statements/upload.
 */
public record StatementUploadResponse(
        UUID statementId,
        String bankName,
        String status,
        int transactionCount,
        String message
) {
    public static StatementUploadResponse of(UUID statementId, String bankName,
                                             Statement.Status status, int transactionCount) {
        return new StatementUploadResponse(
                statementId,
                bankName,
                status.name(),
                transactionCount,
                transactionCount + " transações importadas. Acione POST /api/statements/" + statementId + "/process para categorizar."
        );
    }
}
