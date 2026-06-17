package com.budgetlens.infrastructure.persistence;

import com.budgetlens.domain.model.Insight;
import com.budgetlens.domain.port.InsightRepository;
import com.budgetlens.infrastructure.persistence.jpa.InsightJpaRepository;
import com.budgetlens.infrastructure.persistence.mapper.InsightMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
public class InsightRepositoryImpl implements InsightRepository {

    private final InsightJpaRepository jpa;

    public InsightRepositoryImpl(InsightJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Insight save(Insight insight) {
        return InsightMapper.toDomain(jpa.save(InsightMapper.toEntity(insight)));
    }

    @Override
    public List<Insight> saveAll(List<Insight> insights) {
        return jpa.saveAll(insights.stream().map(InsightMapper::toEntity).toList())
                .stream().map(InsightMapper::toDomain).toList();
    }

    @Override
    public List<Insight> findAllByStatementId(UUID statementId) {
        return jpa.findAllByStatementId(statementId).stream().map(InsightMapper::toDomain).toList();
    }

    @Override
    @Transactional
    public void deleteAllByStatementId(UUID statementId) {
        jpa.deleteAllByStatementId(statementId);
    }
}
