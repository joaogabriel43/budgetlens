package com.budgetlens.infrastructure.persistence;

import com.budgetlens.domain.model.Category;
import com.budgetlens.domain.port.CategoryRepository;
import com.budgetlens.infrastructure.persistence.jpa.CategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.mapper.CategoryMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CategoryRepositoryImpl implements CategoryRepository {

    private final CategoryJpaRepository jpa;

    public CategoryRepositoryImpl(CategoryJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Category save(Category category) {
        return CategoryMapper.toDomain(jpa.save(CategoryMapper.toEntity(category)));
    }

    @Override
    public Optional<Category> findById(UUID id) {
        return jpa.findById(id).map(CategoryMapper::toDomain);
    }

    @Override
    public Optional<Category> findByName(String name) {
        return jpa.findByName(name).map(CategoryMapper::toDomain);
    }

    @Override
    public List<Category> findAllSystemCategories() {
        return jpa.findAllByIsSystemTrue().stream().map(CategoryMapper::toDomain).toList();
    }

    @Override
    public List<Category> findAllByUserId(UUID userId) {
        return jpa.findAllByUserId(userId).stream().map(CategoryMapper::toDomain).toList();
    }

    @Override
    public List<Category> findAllAvailableForUser(UUID userId) {
        return jpa.findAllAvailableForUser(userId).stream().map(CategoryMapper::toDomain).toList();
    }
}
