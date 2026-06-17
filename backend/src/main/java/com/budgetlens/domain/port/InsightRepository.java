package com.budgetlens.domain.port;

import com.budgetlens.domain.model.Insight;

import java.util.List;
import java.util.UUID;

public interface InsightRepository {

    Insight save(Insight insight);

    List<Insight> saveAll(List<Insight> insights);

    List<Insight> findAllByStatementId(UUID statementId);

    void deleteAllByStatementId(UUID statementId);
}
