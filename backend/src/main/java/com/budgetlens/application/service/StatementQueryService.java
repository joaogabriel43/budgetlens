package com.budgetlens.application.service;

import com.budgetlens.application.dto.InsightResponse;
import com.budgetlens.application.dto.PageResponse;
import com.budgetlens.application.dto.StatementListResponse;
import com.budgetlens.application.dto.TransactionResponse;
import com.budgetlens.application.exception.StatementNotFoundException;
import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import com.budgetlens.infrastructure.persistence.jpa.CategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.InsightJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.StatementJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionJpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class StatementQueryService {

    private final StatementJpaRepository statementJpaRepository;
    private final TransactionJpaRepository transactionJpaRepository;
    private final TransactionCategoryJpaRepository transactionCategoryJpaRepository;
    private final CategoryJpaRepository categoryJpaRepository;
    private final InsightJpaRepository insightJpaRepository;

    public StatementQueryService(StatementJpaRepository statementJpaRepository,
                                 TransactionJpaRepository transactionJpaRepository,
                                 TransactionCategoryJpaRepository transactionCategoryJpaRepository,
                                 CategoryJpaRepository categoryJpaRepository,
                                 InsightJpaRepository insightJpaRepository) {
        this.statementJpaRepository = statementJpaRepository;
        this.transactionJpaRepository = transactionJpaRepository;
        this.transactionCategoryJpaRepository = transactionCategoryJpaRepository;
        this.categoryJpaRepository = categoryJpaRepository;
        this.insightJpaRepository = insightJpaRepository;
    }

    public List<StatementListResponse> listStatements(UUID userId) {
        var statements = statementJpaRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        if (statements.isEmpty()) {
            return List.of();
        }

        var statementIds = statements.stream().map(s -> s.getId()).toList();
        var countsList = transactionJpaRepository.countByStatementIdIn(statementIds);
        Map<UUID, Long> countsMap = countsList.stream()
                .collect(Collectors.toMap(
                        TransactionJpaRepository.StatementTransactionCount::getStatementId,
                        TransactionJpaRepository.StatementTransactionCount::getCount
                ));

        return statements.stream()
                .map(s -> StatementListResponse.from(s, countsMap.getOrDefault(s.getId(), 0L)))
                .toList();
    }

    public List<InsightResponse> getInsights(UUID statementId, UUID userId) {
        statementJpaRepository.findByIdAndUserId(statementId, userId)
                .orElseThrow(() -> new StatementNotFoundException(statementId));

        return insightJpaRepository.findAllByStatementId(statementId).stream()
                .map(InsightResponse::from)
                .toList();
    }

    public PageResponse<TransactionResponse> getTransactions(UUID statementId, UUID userId,
                                                             UUID categoryId, int page, int size) {
        statementJpaRepository.findByIdAndUserId(statementId, userId)
                .orElseThrow(() -> new StatementNotFoundException(statementId));

        Pageable pageable = PageRequest.of(page, size, Sort.by("date").descending().and(Sort.by("description")));

        Page<TransactionEntity> txPage = categoryId != null
                ? transactionJpaRepository.findAllByStatementIdAndCategoryId(statementId, categoryId, pageable)
                : transactionJpaRepository.findAllByStatementId(statementId, pageable);

        // Enrich with category info — batch load to avoid N+1
        Map<UUID, CategoryEntity> categoryMap = buildCategoryMap(statementId);

        List<TransactionResponse> responses = txPage.getContent().stream()
                .map(t -> toTransactionResponse(t, categoryMap))
                .toList();

        return PageResponse.of(responses, page, size, txPage.getTotalElements());
    }

    private Map<UUID, CategoryEntity> buildCategoryMap(UUID statementId) {
        List<TransactionCategoryEntity> categorizations =
                transactionCategoryJpaRepository.findAllByStatementId(statementId);

        Set<UUID> categoryIds = categorizations.stream()
                .map(TransactionCategoryEntity::getCategoryId)
                .collect(Collectors.toSet());

        Map<UUID, CategoryEntity> categoriesById = categoryJpaRepository.findAllById(categoryIds).stream()
                .collect(Collectors.toMap(CategoryEntity::getId, c -> c));

        // Map: transactionId → categoryEntity
        return categorizations.stream()
                .collect(Collectors.toMap(
                        TransactionCategoryEntity::getTransactionId,
                        tc -> categoriesById.getOrDefault(tc.getCategoryId(), unknownCategory()),
                        (a, b) -> a
                ));
    }

    private TransactionResponse toTransactionResponse(TransactionEntity t, Map<UUID, CategoryEntity> categoryMap) {
        CategoryEntity cat = categoryMap.get(t.getId());

        // Look up the source from the categorizations
        // For now we get the category info; source requires a separate lookup
        // Done deliberately: source is optional display info, not critical for listing
        return new TransactionResponse(
                t.getId(),
                t.getDate(),
                t.getDescription(),
                t.getAmount(),
                t.getTransactionType(),
                cat != null ? cat.getId() : null,
                cat != null ? cat.getName() : "Sem categoria",
                cat != null ? cat.getColor() : "#B0BEC5",
                null   // source not loaded here for performance — available via category correction endpoint
        );
    }

    private CategoryEntity unknownCategory() {
        var cat = new CategoryEntity();
        cat.setId(UUID.fromString("00000000-0000-0000-0000-000000000000"));
        cat.setName("Outros");
        cat.setColor("#B0BEC5");
        return cat;
    }
}
