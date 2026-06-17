package com.budgetlens.application.service;

import com.budgetlens.application.dto.TransactionResponse;
import com.budgetlens.application.exception.BudgetLensException;
import com.budgetlens.application.exception.StatementNotFoundException;
import com.budgetlens.domain.model.TransactionCategory;
import com.budgetlens.domain.model.UserCorrection;
import com.budgetlens.domain.port.UserCorrectionRepository;
import com.budgetlens.infrastructure.parser.DescriptionNormalizer;
import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import com.budgetlens.infrastructure.persistence.jpa.CategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.StatementJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementa o sistema de aprendizado de preferências do usuário.
 *
 * Chain of Responsibility (prioridade, não inverter — ver CLAUDE.md):
 * 1. USER_CORRECTION — correção explícita (este serviço)
 * 2. LEARNED — padrão aprendido de correções anteriores
 * 3. AI_CACHED — cache da LLM
 * 4. AI — chamada fresca
 * 5. Fallback "Outros"
 */
@Service
public class UserCorrectionServiceImpl implements UserCorrectionService {

    private static final Logger log = LoggerFactory.getLogger(UserCorrectionServiceImpl.class);

    private final UserCorrectionRepository correctionRepository;
    private final TransactionJpaRepository transactionJpaRepository;
    private final TransactionCategoryJpaRepository transactionCategoryJpaRepository;
    private final CategoryJpaRepository categoryJpaRepository;
    private final StatementJpaRepository statementJpaRepository;

    public UserCorrectionServiceImpl(UserCorrectionRepository correctionRepository,
                                     TransactionJpaRepository transactionJpaRepository,
                                     TransactionCategoryJpaRepository transactionCategoryJpaRepository,
                                     CategoryJpaRepository categoryJpaRepository,
                                     StatementJpaRepository statementJpaRepository) {
        this.correctionRepository = correctionRepository;
        this.transactionJpaRepository = transactionJpaRepository;
        this.transactionCategoryJpaRepository = transactionCategoryJpaRepository;
        this.categoryJpaRepository = categoryJpaRepository;
        this.statementJpaRepository = statementJpaRepository;
    }

    @Override
    @Transactional
    public TransactionResponse saveCorrection(UUID userId, UUID transactionId, UUID newCategoryId) {
        // 1. Carrega a transação
        TransactionEntity transaction = transactionJpaRepository.findById(transactionId)
                .orElseThrow(() -> new BudgetLensException("Transação não encontrada: " + transactionId));

        // 2. Valida ownership — o statement da transação deve pertencer ao userId (previne IDOR)
        statementJpaRepository.findByIdAndUserId(transaction.getStatementId(), userId)
                .orElseThrow(() -> new StatementNotFoundException(transaction.getStatementId()));

        CategoryEntity newCategory = categoryJpaRepository.findById(newCategoryId)
                .orElseThrow(() -> new BudgetLensException("Categoria não encontrada: " + newCategoryId));

        // 2. Normaliza a descrição → extrai o padrão de aprendizado
        String pattern = DescriptionNormalizer.normalize(transaction.getDescription());

        // 3. Busca a categorização anterior (para registrar o oldCategoryId)
        UUID oldCategoryId = transactionCategoryJpaRepository
                .findByTransactionId(transactionId)
                .map(TransactionCategoryEntity::getCategoryId)
                .orElse(null);

        // 4. Salva o registro de correção (padrão para aprendizado futuro)
        var correction = new UserCorrection();
        correction.setUserId(userId);
        correction.setTransactionDescriptionPattern(pattern);
        correction.setOldCategoryId(oldCategoryId);
        correction.setNewCategoryId(newCategoryId);
        correctionRepository.save(correction);

        // 5. Atualiza (ou cria) a TransactionCategory desta transação → USER_CORRECTION
        upsertTransactionCategory(transactionId, newCategoryId, TransactionCategory.Source.USER_CORRECTION);

        // 6. Aplica o aprendizado às transações similares do mesmo extrato → LEARNED
        propagateLearning(transaction.getStatementId(), pattern, newCategoryId, transactionId);

        log.info("Correção salva: userId={}, padrão='{}', novaCategoria='{}'",
                userId, pattern, newCategory.getName());

        return buildTransactionResponse(transaction, newCategory, TransactionCategory.Source.USER_CORRECTION);
    }

    @Override
    public Optional<UserCorrection> findMatchingCorrection(UUID userId, String description) {
        String normalized = DescriptionNormalizer.normalize(description);
        return correctionRepository.findMatchingByPrefix(userId, normalized);
    }

    @Override
    public Optional<UserCorrection> findExactCorrection(UUID userId, String description) {
        String normalized = DescriptionNormalizer.normalize(description);
        return correctionRepository.findByUserIdAndDescriptionPattern(userId, normalized);
    }

    /**
     * Re-categoriza todas as transações do mesmo extrato cujo padrão normalizado
     * começa com o padrão aprendido, exceto a transação que originou a correção.
     */
    private void propagateLearning(UUID statementId, String pattern,
                                   UUID newCategoryId, UUID excludeTransactionId) {
        List<TransactionEntity> siblings = transactionJpaRepository.findAllByStatementId(statementId);

        int propagated = 0;
        for (TransactionEntity sibling : siblings) {
            if (sibling.getId().equals(excludeTransactionId)) continue;

            String siblingPattern = DescriptionNormalizer.normalize(sibling.getDescription());
            if (siblingPattern.startsWith(pattern)) {
                upsertTransactionCategory(sibling.getId(), newCategoryId, TransactionCategory.Source.LEARNED);
                propagated++;
            }
        }

        if (propagated > 0) {
            log.info("Aprendizado propagado para {} transações similares (padrão='{}')", propagated, pattern);
        }
    }

    private void upsertTransactionCategory(UUID transactionId, UUID categoryId,
                                            TransactionCategory.Source source) {
        var existing = transactionCategoryJpaRepository.findByTransactionId(transactionId);
        TransactionCategoryEntity entity = existing.orElseGet(TransactionCategoryEntity::new);
        entity.setTransactionId(transactionId);
        entity.setCategoryId(categoryId);
        entity.setSource(source);
        transactionCategoryJpaRepository.save(entity);
    }

    private TransactionResponse buildTransactionResponse(TransactionEntity t,
                                                          CategoryEntity category,
                                                          TransactionCategory.Source source) {
        return new TransactionResponse(
                t.getId(), t.getDate(), t.getDescription(), t.getAmount(),
                t.getTransactionType(), category.getId(), category.getName(),
                category.getColor(), source
        );
    }
}
