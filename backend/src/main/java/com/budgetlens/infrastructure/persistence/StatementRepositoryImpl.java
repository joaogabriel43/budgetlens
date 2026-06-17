package com.budgetlens.infrastructure.persistence;

import com.budgetlens.domain.model.Statement;
import com.budgetlens.domain.port.StatementRepository;
import com.budgetlens.infrastructure.persistence.jpa.StatementJpaRepository;
import com.budgetlens.infrastructure.persistence.mapper.StatementMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class StatementRepositoryImpl implements StatementRepository {

    private final StatementJpaRepository jpa;

    public StatementRepositoryImpl(StatementJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Statement save(Statement statement) {
        var saved = jpa.save(StatementMapper.toEntity(statement));
        return StatementMapper.toDomain(saved);
    }

    @Override
    public Optional<Statement> findById(UUID id) {
        return jpa.findById(id).map(StatementMapper::toDomain);
    }

    @Override
    public Optional<Statement> findByIdAndUserId(UUID id, UUID userId) {
        return jpa.findByIdAndUserId(id, userId).map(StatementMapper::toDomain);
    }

    @Override
    public List<Statement> findAllByUserId(UUID userId) {
        return jpa.findAllByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(StatementMapper::toDomain).toList();
    }

    @Override
    @Transactional
    public void updateStatus(UUID id, Statement.Status status) {
        jpa.updateStatus(id, status);
    }
}
