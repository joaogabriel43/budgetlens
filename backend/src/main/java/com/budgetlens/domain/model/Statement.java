package com.budgetlens.domain.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class Statement {

    public enum Status {
        PENDING,
        PROCESSING,
        CATEGORIZED,
        INSIGHTS_READY
    }

    private UUID id;
    private UUID userId;
    private String bankName;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private String fileName;
    private Status status;
    private LocalDateTime createdAt;

    public Statement() {}

    public Statement(UUID id, UUID userId, String bankName, LocalDate periodStart,
                     LocalDate periodEnd, String fileName, Status status, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.bankName = bankName;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.fileName = fileName;
        this.status = status;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }

    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
