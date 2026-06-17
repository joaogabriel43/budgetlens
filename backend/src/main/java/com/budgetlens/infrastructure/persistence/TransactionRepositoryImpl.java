package com.budgetlens.infrastructure.persistence;

import com.budgetlens.domain.model.Transaction;
import com.budgetlens.domain.port.TransactionRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionJpaRepository;
import com.budgetlens.infrastructure.persistence.mapper.TransactionMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class TransactionRepositoryImpl implements TransactionRepository {

    private final TransactionJpaRepository jpa;

    public TransactionRepositoryImpl(TransactionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Transaction save(Transaction transaction) {
        return TransactionMapper.toDomain(jpa.save(TransactionMapper.toEntity(transaction)));
    }

    @Override
    public List<Transaction> saveAll(List<Transaction> transactions) {
        var entities = transactions.stream().map(TransactionMapper::toEntity).toList();
        return jpa.saveAll(entities).stream().map(TransactionMapper::toDomain).toList();
    }

    @Override
    public Optional<Transaction> findById(UUID id) {
        return jpa.findById(id).map(TransactionMapper::toDomain);
    }

    @Override
    public List<Transaction> findAllByStatementId(UUID statementId) {
        return jpa.findAllByStatementId(statementId)
                .stream().map(TransactionMapper::toDomain).toList();
    }

    @Override
    public long countByStatementId(UUID statementId) {
        return jpa.countByStatementId(statementId);
    }
}
