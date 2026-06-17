package com.budgetlens.application.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpdateCategoryRequest(
        @NotNull(message = "ID da categoria é obrigatório")
        UUID categoryId
) {}
