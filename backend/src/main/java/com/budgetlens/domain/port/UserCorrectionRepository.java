package com.budgetlens.domain.port;

import com.budgetlens.domain.model.UserCorrection;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserCorrectionRepository {

    UserCorrection save(UserCorrection correction);

    /**
     * Busca correção pelo padrão de descrição normalizada para um usuário específico.
     * Busca por igualdade exata. Usado na etapa USER_CORRECTION do Chain of Responsibility.
     */
    Optional<UserCorrection> findByUserIdAndDescriptionPattern(UUID userId, String normalizedPattern);

    /**
     * Busca correção onde a descrição normalizada começa com o padrão salvo (LIKE prefix).
     * Prioriza padrões mais específicos (mais longos).
     * Usado na etapa LEARNED do Chain of Responsibility (ADR-007).
     */
    Optional<UserCorrection> findMatchingByPrefix(UUID userId, String normalizedDescription);

    List<UserCorrection> findAllByUserId(UUID userId);
}
