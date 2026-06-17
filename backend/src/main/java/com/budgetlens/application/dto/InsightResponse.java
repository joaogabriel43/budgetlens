package com.budgetlens.application.dto;

import com.budgetlens.infrastructure.persistence.entity.InsightEntity;

import java.time.LocalDateTime;
import java.util.UUID;

public record InsightResponse(
        UUID id,
        String type,
        String content,
        String period,
        LocalDateTime createdAt
) {
    public static InsightResponse from(InsightEntity e) {
        return new InsightResponse(e.getId(), e.getType(), e.getContent(), e.getPeriod(), e.getCreatedAt());
    }
}
