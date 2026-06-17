package com.budgetlens.domain.port;

import com.budgetlens.domain.model.TransactionCategory;

import java.util.Optional;
import java.util.UUID;

public interface TransactionCategoryRepository {

    TransactionCategory save(TransactionCategory transactionCategory);

    Optional<TransactionCategory> findByTransactionId(UUID transactionId);

    void deleteByTransactionId(UUID transactionId);
}
