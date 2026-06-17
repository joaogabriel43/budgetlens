package com.budgetlens.application.service;

import com.budgetlens.application.dto.CategoryResponse;

import java.util.List;
import java.util.UUID;

public interface CategoryService {

    /**
     * Retorna todas as categorias disponíveis para o usuário:
     * categorias do sistema (is_system=true) + categorias personalizadas do usuário.
     */
    List<CategoryResponse> getAvailableCategories(UUID userId);
}
