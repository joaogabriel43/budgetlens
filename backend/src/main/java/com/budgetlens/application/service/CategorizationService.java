package com.budgetlens.application.service;

import com.budgetlens.application.dto.ProcessJobResponse;
import com.budgetlens.application.dto.StatementStatusResponse;
import com.budgetlens.application.exception.StatementNotFoundException;
import com.budgetlens.domain.port.StatementRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Serviço de orquestração da categorização.
 *
 * Responsabilidades:
 * - Disparar o Job Spring Batch via JobLauncher
 * - Verificar ownership do Statement antes de processar
 * - Retornar o status atual do processamento
 */
@Service
public class CategorizationService {

    private static final Logger log = LoggerFactory.getLogger(CategorizationService.class);

    private final JobLauncher jobLauncher;
    private final Job categorizationJob;
    private final StatementRepository statementRepository;
    private final TransactionJpaRepository transactionJpaRepository;
    private final TransactionCategoryJpaRepository transactionCategoryJpaRepository;

    public CategorizationService(JobLauncher jobLauncher,
                                 Job categorizationJob,
                                 StatementRepository statementRepository,
                                 TransactionJpaRepository transactionJpaRepository,
                                 TransactionCategoryJpaRepository transactionCategoryJpaRepository) {
        this.jobLauncher = jobLauncher;
        this.categorizationJob = categorizationJob;
        this.statementRepository = statementRepository;
        this.transactionJpaRepository = transactionJpaRepository;
        this.transactionCategoryJpaRepository = transactionCategoryJpaRepository;
    }

    /**
     * Verifica ownership e dispara o Job de categorização.
     * O timestamp garante que cada disparo seja uma execução única no Batch.
     */
    public ProcessJobResponse processStatement(UUID statementId, UUID userId) {
        // Verifica ownership — regra de negócio: nunca confiar em IDs do body (CLAUDE.md)
        statementRepository.findByIdAndUserId(statementId, userId)
                .orElseThrow(() -> new StatementNotFoundException(statementId));

        JobParameters params = new JobParametersBuilder()
                .addString("statementId", statementId.toString())
                .addLong("startedAt", System.currentTimeMillis()) // garante unicidade da execução
                .toJobParameters();

        try {
            JobExecution execution = jobLauncher.run(categorizationJob, params);
            log.info("Job disparado — statementId={}, executionId={}, status={}",
                    statementId, execution.getId(), execution.getStatus());
            return new ProcessJobResponse(execution.getId(), statementId, execution.getStatus().name());
        } catch (Exception e) {
            log.error("Erro ao disparar job para statementId={}: {}", statementId, e.getMessage());
            throw new RuntimeException("Falha ao iniciar processamento do extrato: " + e.getMessage(), e);
        }
    }

    /**
     * Retorna o status atual do Statement e o progresso da categorização.
     */
    public StatementStatusResponse getStatus(UUID statementId, UUID userId) {
        var statement = statementRepository.findByIdAndUserId(statementId, userId)
                .orElseThrow(() -> new StatementNotFoundException(statementId));

        int total = (int) transactionJpaRepository.countByStatementId(statementId);
        int categorized = (int) transactionCategoryJpaRepository.countByTransactionStatementId(statementId);

        return StatementStatusResponse.ofStatement(statementId, statement.getStatus(), total, categorized);
    }
}
