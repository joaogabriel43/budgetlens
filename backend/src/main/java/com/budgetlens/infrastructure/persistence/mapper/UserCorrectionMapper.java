package com.budgetlens.infrastructure.persistence.mapper;

import com.budgetlens.domain.model.UserCorrection;
import com.budgetlens.infrastructure.persistence.entity.UserCorrectionEntity;

public final class UserCorrectionMapper {

    private UserCorrectionMapper() {}

    public static UserCorrection toDomain(UserCorrectionEntity e) {
        return new UserCorrection(e.getId(), e.getUserId(),
                e.getTransactionDescriptionPattern(),
                e.getOldCategoryId(), e.getNewCategoryId(), e.getCreatedAt());
    }

    public static UserCorrectionEntity toEntity(UserCorrection uc) {
        var entity = new UserCorrectionEntity();
        entity.setId(uc.getId());
        entity.setUserId(uc.getUserId());
        entity.setTransactionDescriptionPattern(uc.getTransactionDescriptionPattern());
        entity.setOldCategoryId(uc.getOldCategoryId());
        entity.setNewCategoryId(uc.getNewCategoryId());
        return entity;
    }
}
