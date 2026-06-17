package com.budgetlens.application.service;

import com.budgetlens.application.dto.CategoryBreakdownDTO;
import com.budgetlens.application.dto.StatementSummaryResponse;
import com.budgetlens.application.dto.TopTransactionDTO;
import com.budgetlens.application.exception.StatementNotFoundException;
import com.budgetlens.domain.model.Transaction;
import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import com.budgetlens.infrastructure.persistence.jpa.CategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.StatementJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionJpaRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Serviço de cálculo do resumo financeiro do extrato para o dashboard.
 *
 * Calcula: totalIncome, totalExpenses, balance, breakdown por categoria, top 5 gastos.
 */
@Service
public class StatementSummaryService {

    private final StatementJpaRepository statementJpaRepository;
    private final TransactionJpaRepository transactionJpaRepository;
    private final TransactionCategoryJpaRepository transactionCategoryJpaRepository;
    private final CategoryJpaRepository categoryJpaRepository;

    public StatementSummaryService(StatementJpaRepository statementJpaRepository,
                                   TransactionJpaRepository transactionJpaRepository,
                                   TransactionCategoryJpaRepository transactionCategoryJpaRepository,
                                   CategoryJpaRepository categoryJpaRepository) {
        this.statementJpaRepository = statementJpaRepository;
        this.transactionJpaRepository = transactionJpaRepository;
        this.transactionCategoryJpaRepository = transactionCategoryJpaRepository;
        this.categoryJpaRepository = categoryJpaRepository;
    }

    public StatementSummaryResponse getSummary(UUID statementId, UUID userId) {
        // Valida ownership
        statementJpaRepository.findByIdAndUserId(statementId, userId)
                .orElseThrow(() -> new StatementNotFoundException(statementId));

        List<TransactionEntity> transactions = transactionJpaRepository.findAllByStatementId(statementId);

        BigDecimal totalIncome = sumByType(transactions, Transaction.Type.CREDIT);
        BigDecimal totalExpenses = sumByType(transactions, Transaction.Type.DEBIT);
        BigDecimal balance = totalIncome.subtract(totalExpenses);

        // Mapa transactionId → categoryEntity
        Map<UUID, CategoryEntity> categoryByTransaction = buildCategoryMap(statementId);

        List<CategoryBreakdownDTO> breakdown = buildBreakdown(transactions, categoryByTransaction, totalExpenses);
        List<TopTransactionDTO> top5 = buildTop5(transactions, categoryByTransaction);

        return new StatementSummaryResponse(totalIncome, totalExpenses, balance, breakdown, top5);
    }

    private BigDecimal sumByType(List<TransactionEntity> transactions, Transaction.Type type) {
        return transactions.stream()
                .filter(t -> t.getTransactionType() == type)
                .map(TransactionEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Map<UUID, CategoryEntity> buildCategoryMap(UUID statementId) {
        // Carrega todas as categorizações do extrato de uma vez — evita N+1
        List<TransactionCategoryEntity> categories =
                transactionCategoryJpaRepository.findAllByStatementId(statementId);

        Set<UUID> categoryIds = categories.stream()
                .map(TransactionCategoryEntity::getCategoryId)
                .collect(Collectors.toSet());

        Map<UUID, CategoryEntity> categoryById = categoryJpaRepository.findAllById(categoryIds).stream()
                .collect(Collectors.toMap(CategoryEntity::getId, c -> c));

        return categories.stream()
                .collect(Collectors.toMap(
                        TransactionCategoryEntity::getTransactionId,
                        tc -> categoryById.getOrDefault(tc.getCategoryId(), unknownCategory()),
                        (a, b) -> a
                ));
    }

    private List<CategoryBreakdownDTO> buildBreakdown(List<TransactionEntity> transactions,
                                                       Map<UUID, CategoryEntity> categoryByTx,
                                                       BigDecimal totalExpenses) {
        // Agrupa débitos por categoria
        Map<UUID, List<TransactionEntity>> groupedByCategory = transactions.stream()
                .filter(t -> t.getTransactionType() == Transaction.Type.DEBIT)
                .collect(Collectors.groupingBy(t -> {
                    CategoryEntity cat = categoryByTx.get(t.getId());
                    return cat != null ? cat.getId() : UUID.fromString("00000000-0000-0000-0000-000000000000");
                }));

        Map<UUID, CategoryEntity> categories = categoryByTx.values().stream()
                .collect(Collectors.toMap(CategoryEntity::getId, c -> c, (a, b) -> a));

        return groupedByCategory.entrySet().stream()
                .map(entry -> {
                    UUID catId = entry.getKey();
                    List<TransactionEntity> txs = entry.getValue();
                    BigDecimal total = txs.stream().map(TransactionEntity::getAmount)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);

                    double percentage = totalExpenses.compareTo(BigDecimal.ZERO) > 0
                            ? total.divide(totalExpenses, 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                            .doubleValue()
                            : 0.0;

                    CategoryEntity cat = categories.getOrDefault(catId, unknownCategory());
                    return new CategoryBreakdownDTO(catId, cat.getName(), cat.getColor(),
                            total, percentage, txs.size());
                })
                .sorted(Comparator.comparing(CategoryBreakdownDTO::total).reversed())
                .toList();
    }

    private List<TopTransactionDTO> buildTop5(List<TransactionEntity> transactions,
                                               Map<UUID, CategoryEntity> categoryByTx) {
        return transactions.stream()
                .filter(t -> t.getTransactionType() == Transaction.Type.DEBIT)
                .sorted(Comparator.comparing(TransactionEntity::getAmount).reversed())
                .limit(5)
                .map(t -> {
                    CategoryEntity cat = categoryByTx.getOrDefault(t.getId(), unknownCategory());
                    return new TopTransactionDTO(t.getDescription(), t.getAmount(), cat.getName(), t.getDate());
                })
                .toList();
    }

    private CategoryEntity unknownCategory() {
        var cat = new CategoryEntity();
        cat.setId(UUID.fromString("00000000-0000-0000-0000-000000000000"));
        cat.setName("Outros");
        cat.setColor("#B0BEC5");
        return cat;
    }
}
