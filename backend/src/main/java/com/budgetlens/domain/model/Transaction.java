package com.budgetlens.domain.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public class Transaction {

    public enum Type {
        DEBIT,
        CREDIT
    }

    private UUID id;
    private UUID statementId;
    private LocalDate date;
    private String description;
    private BigDecimal amount;
    private Type transactionType;
    private String rawText;

    public Transaction() {}

    public Transaction(UUID id, UUID statementId, LocalDate date, String description,
                       BigDecimal amount, Type transactionType, String rawText) {
        this.id = id;
        this.statementId = statementId;
        this.date = date;
        this.description = description;
        this.amount = amount;
        this.transactionType = transactionType;
        this.rawText = rawText;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getStatementId() { return statementId; }
    public void setStatementId(UUID statementId) { this.statementId = statementId; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public Type getTransactionType() { return transactionType; }
    public void setTransactionType(Type transactionType) { this.transactionType = transactionType; }

    public String getRawText() { return rawText; }
    public void setRawText(String rawText) { this.rawText = rawText; }
}
