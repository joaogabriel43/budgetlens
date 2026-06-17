package com.budgetlens.domain.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class Insight {

    private UUID id;
    private UUID statementId;
    private String type;
    private String content;
    private String period;
    private LocalDateTime createdAt;

    public Insight() {}

    public Insight(UUID id, UUID statementId, String type, String content,
                   String period, LocalDateTime createdAt) {
        this.id = id;
        this.statementId = statementId;
        this.type = type;
        this.content = content;
        this.period = period;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getStatementId() { return statementId; }
    public void setStatementId(UUID statementId) { this.statementId = statementId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
