package com.budgetlens.infrastructure.persistence.jpa;

import com.budgetlens.infrastructure.persistence.entity.InsightEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InsightJpaRepository extends JpaRepository<InsightEntity, UUID> {

    List<InsightEntity> findAllByStatementId(UUID statementId);

    void deleteAllByStatementId(UUID statementId);
}
