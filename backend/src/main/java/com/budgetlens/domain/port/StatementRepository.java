package com.budgetlens.domain.port;

import com.budgetlens.domain.model.Statement;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StatementRepository {

    Statement save(Statement statement);

    Optional<Statement> findById(UUID id);

    Optional<Statement> findByIdAndUserId(UUID id, UUID userId);

    List<Statement> findAllByUserId(UUID userId);

    void updateStatus(UUID id, Statement.Status status);
}
