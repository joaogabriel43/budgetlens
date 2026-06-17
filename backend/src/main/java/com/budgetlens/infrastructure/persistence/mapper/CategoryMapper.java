package com.budgetlens.infrastructure.persistence.mapper;

import com.budgetlens.domain.model.Category;
import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;

public final class CategoryMapper {

    private CategoryMapper() {}

    public static Category toDomain(CategoryEntity e) {
        return new Category(e.getId(), e.getName(), e.getIcon(), e.getColor(),
                e.isSystem(), e.getUserId());
    }

    public static CategoryEntity toEntity(Category c) {
        var entity = new CategoryEntity();
        entity.setId(c.getId());
        entity.setName(c.getName());
        entity.setIcon(c.getIcon());
        entity.setColor(c.getColor());
        entity.setSystem(c.isSystem());
        entity.setUserId(c.getUserId());
        return entity;
    }
}
