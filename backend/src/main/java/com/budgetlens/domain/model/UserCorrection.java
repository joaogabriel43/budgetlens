package com.budgetlens.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class UserCorrection {

    private UUID id;
    private UUID userId;
    private String transactionDescriptionPattern;
    private UUID oldCategoryId;
    private UUID newCategoryId;
    private LocalDateTime createdAt;

    public UserCorrection() {}

    public UserCorrection(UUID id, UUID userId, String transactionDescriptionPattern,
                          UUID oldCategoryId, UUID newCategoryId, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.transactionDescriptionPattern = transactionDescriptionPattern;
        this.oldCategoryId = oldCategoryId;
        this.newCategoryId = newCategoryId;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getTransactionDescriptionPattern() { return transactionDescriptionPattern; }
    public void setTransactionDescriptionPattern(String transactionDescriptionPattern) {
        this.transactionDescriptionPattern = transactionDescriptionPattern;
    }

    public UUID getOldCategoryId() { return oldCategoryId; }
    public void setOldCategoryId(UUID oldCategoryId) { this.oldCategoryId = oldCategoryId; }

    public UUID getNewCategoryId() { return newCategoryId; }
    public void setNewCategoryId(UUID newCategoryId) { this.newCategoryId = newCategoryId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
