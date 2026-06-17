package com.budgetlens.infrastructure.persistence.mapper;

import com.budgetlens.domain.model.Insight;
import com.budgetlens.infrastructure.persistence.entity.InsightEntity;

public final class InsightMapper {

    private InsightMapper() {}

    public static Insight toDomain(InsightEntity e) {
        return new Insight(e.getId(), e.getStatementId(), e.getType(),
                e.getContent(), e.getPeriod(), e.getCreatedAt());
    }

    public static InsightEntity toEntity(Insight i) {
        var entity = new InsightEntity();
        entity.setId(i.getId());
        entity.setStatementId(i.getStatementId());
        entity.setType(i.getType());
        entity.setContent(i.getContent());
        entity.setPeriod(i.getPeriod());
        return entity;
    }
}
