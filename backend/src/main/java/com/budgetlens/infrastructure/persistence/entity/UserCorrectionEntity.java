package com.budgetlens.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_corrections")
public class UserCorrectionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "transaction_description_pattern", nullable = false, length = 500)
    private String transactionDescriptionPattern;

    @Column(name = "old_category_id")
    private UUID oldCategoryId;

    @Column(name = "new_category_id", nullable = false)
    private UUID newCategoryId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        this.createdAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getTransactionDescriptionPattern() { return transactionDescriptionPattern; }
    public void setTransactionDescriptionPattern(String pattern) {
        this.transactionDescriptionPattern = pattern;
    }

    public UUID getOldCategoryId() { return oldCategoryId; }
    public void setOldCategoryId(UUID oldCategoryId) { this.oldCategoryId = oldCategoryId; }

    public UUID getNewCategoryId() { return newCategoryId; }
    public void setNewCategoryId(UUID newCategoryId) { this.newCategoryId = newCategoryId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
