package com.budgetlens.infrastructure.batch;

import com.budgetlens.application.service.UserCorrectionService;
import com.budgetlens.domain.model.TransactionCategory;
import com.budgetlens.domain.model.UserCorrection;
import com.budgetlens.infrastructure.ai.CategorizationCache;
import com.budgetlens.infrastructure.ai.CategoryResult;
import com.budgetlens.infrastructure.ai.OpenAIClient;
import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.StatementEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import com.budgetlens.infrastructure.persistence.jpa.CategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.StatementJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Processor do Spring Batch — implementa o Chain of Responsibility de categorização:
 *
 * 1. USER_CORRECTION — correção explícita registrada pelo usuário
 * 2. LEARNED         — padrão aprendido de correções anteriores
 * 3. AI_CACHED       — resultado cacheado da LLM
 * 4. AI              — chamada fresca à LLM (OpenAI)
 * 5. Fallback "Outros" — se tudo falhar
 *
 * NUNCA inverter essa ordem — ver CLAUDE.md, seção Regras de Negócio.
 */
@Component
@StepScope
public class CategorizationProcessor implements ItemProcessor<TransactionEntity, TransactionCategoryEntity> {

    private static final Logger log = LoggerFactory.getLogger(CategorizationProcessor.class);

    private final OpenAIClient openAIClient;
    private final CategorizationCache cache;
    private final CategoryJpaRepository categoryRepository;
    private final TransactionCategoryJpaRepository transactionCategoryRepository;
    private final StatementJpaRepository statementJpaRepository;
    private final UserCorrectionService userCorrectionService;

    @Value("#{jobParameters['statementId']}")
    private String statementId;

    // Carregados uma vez por execução de Step (lazy init em process())
    private List<String> categoryNames;
    private Map<String, UUID> categoryIdByName;
    private UUID userId; // userId do dono do extrato

    public CategorizationProcessor(OpenAIClient openAIClient,
                                   CategorizationCache cache,
                                   CategoryJpaRepository categoryRepository,
                                   TransactionCategoryJpaRepository transactionCategoryRepository,
                                   StatementJpaRepository statementJpaRepository,
                                   UserCorrectionService userCorrectionService) {
        this.openAIClient = openAIClient;
        this.cache = cache;
        this.categoryRepository = categoryRepository;
        this.transactionCategoryRepository = transactionCategoryRepository;
        this.statementJpaRepository = statementJpaRepository;
        this.userCorrectionService = userCorrectionService;
    }

    @Override
    public TransactionCategoryEntity process(TransactionEntity transaction) {
        if (categoryNames == null) {
            loadStepContext();
        }

        // Pula transações já categorizadas (ex: reprocessamento ou correção manual)
        Optional<TransactionCategoryEntity> existing =
                transactionCategoryRepository.findByTransactionId(transaction.getId());
        if (existing.isPresent()) {
            log.debug("Transação {} já categorizada (source={}) — pulando",
                    transaction.getId(), existing.get().getSource());
            return null;
        }

        CategoryResult result = runChainOfResponsibility(transaction.getDescription());
        UUID categoryId = resolveCategoryId(result.categoryName());

        log.debug("Transação '{}' → '{}' ({})",
                transaction.getDescription(), result.categoryName(), result.source());

        var entity = new TransactionCategoryEntity();
        entity.setTransactionId(transaction.getId());
        entity.setCategoryId(categoryId);
        entity.setConfidenceScore(result.confidenceScore());
        entity.setSource(result.source());
        return entity;
    }

    /**
     * Chain of Responsibility — ordem obrigatória (CLAUDE.md):
     * USER_CORRECTION → LEARNED → AI_CACHED → AI → Fallback
     */
    private CategoryResult runChainOfResponsibility(String description) {
        // 1. USER_CORRECTION — correção explícita pelo padrão exato da descrição normalizada
        if (userId != null) {
            Optional<UserCorrection> userCorrection = userCorrectionService.findExactCorrection(userId, description);
            if (userCorrection.isPresent()) {
                String categoryName = resolveCategoryName(userCorrection.get().getNewCategoryId());
                log.debug("USER_CORRECTION match para '{}'", description);
                return new CategoryResult(categoryName, java.math.BigDecimal.ONE,
                        TransactionCategory.Source.USER_CORRECTION);
            }
        }

        // 2. LEARNED — padrão aprendido de correção anterior (prefixo)
        if (userId != null) {
            Optional<UserCorrection> learned = userCorrectionService.findMatchingCorrection(userId, description);
            if (learned.isPresent()) {
                String categoryName = resolveCategoryName(learned.get().getNewCategoryId());
                log.debug("LEARNED match para '{}'", description);
                return new CategoryResult(categoryName, java.math.BigDecimal.ONE, TransactionCategory.Source.LEARNED);
            }
        }

        // 3. AI_CACHED + AI — via cache com fallback para OpenAI
        try {
            return cache.getOrCompute(description,
                    () -> openAIClient.categorize(description, categoryNames));
        } catch (Exception e) {
            log.error("Falha na categorização de '{}': {} — fallback 'Outros'", description, e.getMessage());
            return CategoryResult.fallback();
        }
    }

    private UUID resolveCategoryId(String categoryName) {
        UUID id = categoryIdByName.get(categoryName);
        if (id == null) {
            log.warn("Categoria '{}' não encontrada no mapa — usando 'Outros'", categoryName);
            id = categoryIdByName.getOrDefault("Outros", categoryIdByName.values().iterator().next());
        }
        return id;
    }

    private String resolveCategoryName(UUID categoryId) {
        return categoryIdByName.entrySet().stream()
                .filter(e -> e.getValue().equals(categoryId))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("Outros");
    }

    private void loadStepContext() {
        // Carrega categorias do sistema
        List<CategoryEntity> categories = categoryRepository.findAllByIsSystemTrue();
        categoryNames = categories.stream().map(CategoryEntity::getName).toList();
        categoryIdByName = categories.stream()
                .collect(Collectors.toMap(CategoryEntity::getName, CategoryEntity::getId));

        // Carrega o userId do extrato (necessário para buscar correções do usuário)
        if (statementId != null) {
            statementJpaRepository.findById(UUID.fromString(statementId))
                    .map(StatementEntity::getUserId)
                    .ifPresent(id -> this.userId = id);
        }

        log.info("CategorizationProcessor carregado: {} categorias, userId={}", categoryNames.size(), userId);
    }
}
