package com.budgetlens.domain.port;

import com.budgetlens.domain.model.Category;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository {

    Category save(Category category);

    Optional<Category> findById(UUID id);

    Optional<Category> findByName(String name);

    List<Category> findAllSystemCategories();

    List<Category> findAllByUserId(UUID userId);

    /** Retorna categorias do sistema + categorias do usuário */
    List<Category> findAllAvailableForUser(UUID userId);
}
