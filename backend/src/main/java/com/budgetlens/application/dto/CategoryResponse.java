package com.budgetlens.application.dto;

import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;

import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String name,
        String icon,
        String color,
        boolean isSystem
) {
    public static CategoryResponse from(CategoryEntity e) {
        return new CategoryResponse(e.getId(), e.getName(), e.getIcon(), e.getColor(), e.isSystem());
    }
}
