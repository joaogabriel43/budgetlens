package com.budgetlens.application.service;

import com.budgetlens.application.dto.TransactionResponse;
import com.budgetlens.domain.model.UserCorrection;

import java.util.Optional;
import java.util.UUID;

public interface UserCorrectionService {

    /**
     * Salva a correção do usuário e aplica o aprendizado:
     * 1. Normaliza a descrição da transação → extrai padrão
     * 2. Persiste em user_corrections
     * 3. Atualiza a TransactionCategory da transação atual → source=USER_CORRECTION
     * 4. Re-categoriza transações similares no mesmo extrato → source=LEARNED
     *
     * @return a transação atualizada com a nova categoria
     */
    TransactionResponse saveCorrection(UUID userId, UUID transactionId, UUID newCategoryId);

    /**
     * Verifica se existe uma correção do usuário cujo padrão é prefixo da descrição normalizada.
     * Usado no Chain of Responsibility do CategorizationProcessor (etapa LEARNED).
     */
    Optional<UserCorrection> findMatchingCorrection(UUID userId, String description);

    /**
     * Verifica se existe uma correção do usuário cujo padrão é exatamente igual
     * à descrição normalizada. Usado na etapa USER_CORRECTION (prioridade máxima)
     * do Chain of Responsibility.
     */
    Optional<UserCorrection> findExactCorrection(UUID userId, String description);
}
