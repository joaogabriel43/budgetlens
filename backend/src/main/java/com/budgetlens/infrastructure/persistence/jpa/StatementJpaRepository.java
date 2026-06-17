package com.budgetlens.infrastructure.persistence.jpa;

import com.budgetlens.domain.model.Statement;
import com.budgetlens.infrastructure.persistence.entity.StatementEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StatementJpaRepository extends JpaRepository<StatementEntity, UUID> {

    Optional<StatementEntity> findByIdAndUserId(UUID id, UUID userId);

    List<StatementEntity> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

    @Modifying
    @Query("UPDATE StatementEntity s SET s.status = :status WHERE s.id = :id")
    void updateStatus(@Param("id") UUID id, @Param("status") Statement.Status status);
}
