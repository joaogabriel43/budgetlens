package com.budgetlens.application.dto;

import com.budgetlens.domain.model.Statement;
import com.budgetlens.infrastructure.persistence.entity.StatementEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record StatementListResponse(
        UUID id,
        String bankName,
        LocalDate periodStart,
        LocalDate periodEnd,
        String status,
        long transactionCount,
        LocalDateTime createdAt
) {
    public static StatementListResponse from(StatementEntity e, long transactionCount) {
        return new StatementListResponse(
                e.getId(), e.getBankName(), e.getPeriodStart(), e.getPeriodEnd(),
                e.getStatus().name(), transactionCount, e.getCreatedAt()
        );
    }
}
