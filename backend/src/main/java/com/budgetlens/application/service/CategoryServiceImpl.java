package com.budgetlens.application.service;

import com.budgetlens.application.dto.CategoryResponse;
import com.budgetlens.infrastructure.persistence.jpa.CategoryJpaRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryJpaRepository categoryJpaRepository;

    public CategoryServiceImpl(CategoryJpaRepository categoryJpaRepository) {
        this.categoryJpaRepository = categoryJpaRepository;
    }

    @Override
    public List<CategoryResponse> getAvailableCategories(UUID userId) {
        return categoryJpaRepository.findAllAvailableForUser(userId).stream()
                .map(CategoryResponse::from)
                .toList();
    }
}
