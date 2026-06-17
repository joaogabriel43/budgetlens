package com.budgetlens.infrastructure.persistence;

import com.budgetlens.domain.model.TransactionCategory;
import com.budgetlens.domain.port.TransactionCategoryRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.mapper.TransactionCategoryMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
public class TransactionCategoryRepositoryImpl implements TransactionCategoryRepository {

    private final TransactionCategoryJpaRepository jpa;

    public TransactionCategoryRepositoryImpl(TransactionCategoryJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public TransactionCategory save(TransactionCategory transactionCategory) {
        return TransactionCategoryMapper.toDomain(
                jpa.save(TransactionCategoryMapper.toEntity(transactionCategory)));
    }

    @Override
    public Optional<TransactionCategory> findByTransactionId(UUID transactionId) {
        return jpa.findByTransactionId(transactionId).map(TransactionCategoryMapper::toDomain);
    }

    @Override
    @Transactional
    public void deleteByTransactionId(UUID transactionId) {
        jpa.deleteByTransactionId(transactionId);
    }
}
