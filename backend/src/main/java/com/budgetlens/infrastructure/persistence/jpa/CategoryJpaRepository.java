package com.budgetlens.infrastructure.persistence.jpa;

import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryJpaRepository extends JpaRepository<CategoryEntity, UUID> {

    Optional<CategoryEntity> findByName(String name);

    List<CategoryEntity> findAllByIsSystemTrue();

    List<CategoryEntity> findAllByUserId(UUID userId);

    @Query("SELECT c FROM CategoryEntity c WHERE c.isSystem = TRUE OR c.userId = :userId")
    List<CategoryEntity> findAllAvailableForUser(UUID userId);
}
