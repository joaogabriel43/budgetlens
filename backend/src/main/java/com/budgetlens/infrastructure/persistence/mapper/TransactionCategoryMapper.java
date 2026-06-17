package com.budgetlens.infrastructure.persistence.mapper;

import com.budgetlens.domain.model.TransactionCategory;
import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;

public final class TransactionCategoryMapper {

    private TransactionCategoryMapper() {}

    public static TransactionCategory toDomain(TransactionCategoryEntity e) {
        return new TransactionCategory(e.getId(), e.getTransactionId(), e.getCategoryId(),
                e.getConfidenceScore(), e.getSource(), e.getCreatedAt());
    }

    public static TransactionCategoryEntity toEntity(TransactionCategory tc) {
        var entity = new TransactionCategoryEntity();
        entity.setId(tc.getId());
        entity.setTransactionId(tc.getTransactionId());
        entity.setCategoryId(tc.getCategoryId());
        entity.setConfidenceScore(tc.getConfidenceScore());
        entity.setSource(tc.getSource());
        return entity;
    }
}
