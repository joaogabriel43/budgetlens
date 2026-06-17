package com.budgetlens.infrastructure.persistence.jpa;

import com.budgetlens.infrastructure.persistence.entity.UserCorrectionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserCorrectionJpaRepository extends JpaRepository<UserCorrectionEntity, UUID> {

    Optional<UserCorrectionEntity> findByUserIdAndTransactionDescriptionPattern(UUID userId, String pattern);

    List<UserCorrectionEntity> findAllByUserId(UUID userId);

    /**
     * Busca uma correção onde a descrição normalizada começa com o padrão salvo.
     * Exemplo: padrão="ifood" → match para "ifood" e "ifood restaurante".
     * Prioriza correções mais específicas (padrão mais longo) via ORDER BY.
     */
    @Query("SELECT uc FROM UserCorrectionEntity uc " +
           "WHERE uc.userId = :userId " +
           "AND :normalizedDescription LIKE CONCAT(uc.transactionDescriptionPattern, '%') " +
           "ORDER BY LENGTH(uc.transactionDescriptionPattern) DESC")
    List<UserCorrectionEntity> findMatchingByUserIdAndDescription(
            @Param("userId") UUID userId,
            @Param("normalizedDescription") String normalizedDescription);
}
