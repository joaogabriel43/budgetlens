package com.budgetlens.infrastructure.persistence.jpa;

import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface TransactionJpaRepository extends JpaRepository<TransactionEntity, UUID> {

    List<TransactionEntity> findAllByStatementId(UUID statementId);

    long countByStatementId(UUID statementId);

    @Query("SELECT t.statementId AS statementId, COUNT(t) AS count " +
           "FROM TransactionEntity t " +
           "WHERE t.statementId IN :statementIds " +
           "GROUP BY t.statementId")
    List<StatementTransactionCount> countByStatementIdIn(@Param("statementIds") List<UUID> statementIds);

    interface StatementTransactionCount {
        UUID getStatementId();
        long getCount();
    }

    Page<TransactionEntity> findAllByStatementId(UUID statementId, Pageable pageable);

    /**
     * Transações de um extrato filtradas por categoria — JOIN com transaction_categories.
     * Usado no endpoint GET /statements/{id}/transactions?categoryId=...
     */
    @Query("SELECT t FROM TransactionEntity t " +
           "JOIN TransactionCategoryEntity tc ON tc.transactionId = t.id " +
           "WHERE t.statementId = :statementId AND tc.categoryId = :categoryId")
    Page<TransactionEntity> findAllByStatementIdAndCategoryId(
            @Param("statementId") UUID statementId,
            @Param("categoryId") UUID categoryId,
            Pageable pageable);
}
