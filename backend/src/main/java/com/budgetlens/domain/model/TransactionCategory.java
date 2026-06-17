package com.budgetlens.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class TransactionCategory {

    public enum Source {
        AI,
        AI_CACHED,
        LEARNED,
        USER_CORRECTION
    }

    private UUID id;
    private UUID transactionId;
    private UUID categoryId;
    private BigDecimal confidenceScore;
    private Source source;
    private LocalDateTime createdAt;

    public TransactionCategory() {}

    public TransactionCategory(UUID id, UUID transactionId, UUID categoryId,
                               BigDecimal confidenceScore, Source source, LocalDateTime createdAt) {
        this.id = id;
        this.transactionId = transactionId;
        this.categoryId = categoryId;
        this.confidenceScore = confidenceScore;
        this.source = source;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTransactionId() { return transactionId; }
    public void setTransactionId(UUID transactionId) { this.transactionId = transactionId; }

    public UUID getCategoryId() { return categoryId; }
    public void setCategoryId(UUID categoryId) { this.categoryId = categoryId; }

    public BigDecimal getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(BigDecimal confidenceScore) { this.confidenceScore = confidenceScore; }

    public Source getSource() { return source; }
    public void setSource(Source source) { this.source = source; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
