package com.budgetlens.presentation.controller;

import com.budgetlens.application.dto.TransactionResponse;
import com.budgetlens.application.dto.UpdateCategoryRequest;
import com.budgetlens.application.service.UserCorrectionService;
import com.budgetlens.infrastructure.security.SecurityContextUtils;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Controller REST para operações em transações individuais.
 *
 * PATCH /api/transactions/{id}/category — corrige a categoria de uma transação.
 *   - Persiste a correção do usuário
 *   - Propaga o aprendizado para transações similares no mesmo extrato (source=LEARNED)
 *   - Retorna a transação com a nova categoria
 */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final UserCorrectionService userCorrectionService;

    public TransactionController(UserCorrectionService userCorrectionService) {
        this.userCorrectionService = userCorrectionService;
    }

    @PatchMapping("/{id}/category")
    public ResponseEntity<TransactionResponse> updateCategory(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCategoryRequest request) {
        UUID userId = SecurityContextUtils.getCurrentUserId();
        TransactionResponse response = userCorrectionService.saveCorrection(userId, id, request.categoryId());
        return ResponseEntity.ok(response);
    }
}
