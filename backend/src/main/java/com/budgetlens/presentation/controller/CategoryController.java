package com.budgetlens.presentation.controller;

import com.budgetlens.application.dto.CategoryResponse;
import com.budgetlens.application.service.CategoryService;
import com.budgetlens.infrastructure.security.SecurityContextUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Controller REST para listagem de categorias.
 *
 * GET /api/categories — retorna categorias do sistema + categorias personalizadas do usuário,
 *                       ordenadas por is_system (sistema primeiro) e nome.
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> listCategories() {
        UUID userId = SecurityContextUtils.getCurrentUserId();
        return ResponseEntity.ok(categoryService.getAvailableCategories(userId));
    }
}
