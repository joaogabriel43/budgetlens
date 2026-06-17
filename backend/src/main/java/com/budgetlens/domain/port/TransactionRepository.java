package com.budgetlens.domain.port;

import com.budgetlens.domain.model.Transaction;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository {

    Transaction save(Transaction transaction);

    List<Transaction> saveAll(List<Transaction> transactions);

    Optional<Transaction> findById(UUID id);

    List<Transaction> findAllByStatementId(UUID statementId);

    long countByStatementId(UUID statementId);
}
