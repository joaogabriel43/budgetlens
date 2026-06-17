package com.budgetlens.infrastructure.batch;

import com.budgetlens.application.service.InsightGeneratorService;
import com.budgetlens.domain.model.Statement;
import com.budgetlens.infrastructure.persistence.jpa.StatementJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Listener do Job de categorização — atualiza o status do Statement
 * antes e após a execução do job.
 *
 * Ciclo de vida:
 * - beforeJob: PENDING → PROCESSING
 * - afterJob (sucesso): PROCESSING → CATEGORIZED → gera insights → INSIGHTS_READY
 * - afterJob (falha): mantém PROCESSING (permite retry manual)
 *
 * A geração de insights é acionada aqui, ao final do job de categorização,
 * garantindo que o pipeline seja assíncrono e não bloqueie o upload do extrato.
 */
@Component
public class StatementStatusListener implements JobExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(StatementStatusListener.class);

    private final StatementJpaRepository statementJpaRepository;
    private final InsightGeneratorService insightGeneratorService;

    public StatementStatusListener(StatementJpaRepository statementJpaRepository,
                                   InsightGeneratorService insightGeneratorService) {
        this.statementJpaRepository = statementJpaRepository;
        this.insightGeneratorService = insightGeneratorService;
    }

    @Override
    @Transactional
    public void beforeJob(JobExecution jobExecution) {
        UUID statementId = extractStatementId(jobExecution);
        if (statementId == null) return;

        statementJpaRepository.updateStatus(statementId, Statement.Status.PROCESSING);
        log.info("Job iniciado — statementId={} → PROCESSING", statementId);
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        UUID statementId = extractStatementId(jobExecution);
        if (statementId == null) return;

        if (jobExecution.getStatus() == BatchStatus.COMPLETED) {
            statementJpaRepository.updateStatus(statementId, Statement.Status.CATEGORIZED);
            log.info("Job concluído — statementId={} → CATEGORIZED", statementId);

            // Gera insights financeiros via LLM — atualiza para INSIGHTS_READY internamente
            try {
                insightGeneratorService.generateInsights(statementId);
            } catch (Exception e) {
                // Falha no insight não deve reverter a categorização
                log.error("Falha ao gerar insights para statementId={}: {}", statementId, e.getMessage());
            }
        } else {
            log.warn("Job finalizado com status {} — statementId={} mantém PROCESSING",
                    jobExecution.getStatus(), statementId);
        }
    }

    private UUID extractStatementId(JobExecution jobExecution) {
        String raw = jobExecution.getJobParameters().getString("statementId");
        if (raw == null) {
            log.error("JobParameter 'statementId' não encontrado");
            return null;
        }
        return UUID.fromString(raw);
    }
}
