package com.budgetlens.infrastructure.persistence.jpa;

import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionCategoryJpaRepository extends JpaRepository<TransactionCategoryEntity, UUID> {

    Optional<TransactionCategoryEntity> findByTransactionId(UUID transactionId);

    void deleteByTransactionId(UUID transactionId);

    /** Conta transações categorizadas para um dado Statement — usado no endpoint de status. */
    @Query("SELECT COUNT(tc) FROM TransactionCategoryEntity tc " +
           "JOIN TransactionEntity t ON tc.transactionId = t.id " +
           "WHERE t.statementId = :statementId")
    long countByTransactionStatementId(@Param("statementId") UUID statementId);

    /** Carrega todas as categorizações de um extrato — evita N+1 no summary e insights. */
    @Query("SELECT tc FROM TransactionCategoryEntity tc " +
           "JOIN TransactionEntity t ON tc.transactionId = t.id " +
           "WHERE t.statementId = :statementId")
    List<TransactionCategoryEntity> findAllByStatementId(@Param("statementId") UUID statementId);

    /** Remove todas as categorizações de um extrato — usado ao regenerar insights. */
    @Modifying
    @Query("DELETE FROM TransactionCategoryEntity tc " +
           "WHERE tc.transactionId IN " +
           "(SELECT t.id FROM TransactionEntity t WHERE t.statementId = :statementId)")
    void deleteAllByStatementId(@Param("statementId") UUID statementId);
}
