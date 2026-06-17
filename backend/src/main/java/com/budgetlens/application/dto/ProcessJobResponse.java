package com.budgetlens.application.dto;

import java.util.UUID;

/**
 * Resposta do endpoint POST /api/statements/{id}/process.
 */
public record ProcessJobResponse(
        Long jobExecutionId,
        UUID statementId,
        String status
) {}
