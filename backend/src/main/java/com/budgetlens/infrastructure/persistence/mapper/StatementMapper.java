package com.budgetlens.infrastructure.persistence.mapper;

import com.budgetlens.domain.model.Statement;
import com.budgetlens.infrastructure.persistence.entity.StatementEntity;

public final class StatementMapper {

    private StatementMapper() {}

    public static Statement toDomain(StatementEntity e) {
        return new Statement(
                e.getId(),
                e.getUserId(),
                e.getBankName(),
                e.getPeriodStart(),
                e.getPeriodEnd(),
                e.getFileName(),
                e.getStatus(),
                e.getCreatedAt()
        );
    }

    public static StatementEntity toEntity(Statement s) {
        var entity = new StatementEntity();
        entity.setId(s.getId());
        entity.setUserId(s.getUserId());
        entity.setBankName(s.getBankName());
        entity.setPeriodStart(s.getPeriodStart());
        entity.setPeriodEnd(s.getPeriodEnd());
        entity.setFileName(s.getFileName());
        entity.setStatus(s.getStatus());
        return entity;
    }
}
