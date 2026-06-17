package com.budgetlens.infrastructure.batch;

import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.database.JpaPagingItemReader;
import org.springframework.batch.item.database.builder.JpaPagingItemReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.util.Map;
import java.util.UUID;

/**
 * Configuração do Spring Batch Job de categorização de transações.
 *
 * Fluxo:
 * Reader → lê TransactionEntity sem categorização (paginado, 50 itens)
 * Processor → chama OpenAI via cache → retorna TransactionCategoryEntity
 * Writer → persiste TransactionCategoryEntity no banco
 *
 * IMPORTANTE: spring.batch.job.enabled=false — jobs só rodam via JobLauncher (ADR-005).
 */
@Configuration
public class CategorizationJobConfig {

    @Bean
    public Job categorizationJob(JobRepository jobRepository,
                                 Step categorizationStep,
                                 StatementStatusListener listener) {
        return new JobBuilder("categorizationJob", jobRepository)
                .listener(listener)
                .start(categorizationStep)
                .build();
    }

    @Bean
    public Step categorizationStep(JobRepository jobRepository,
                                   PlatformTransactionManager transactionManager,
                                   JpaPagingItemReader<TransactionEntity> transactionReader,
                                   CategorizationProcessor processor,
                                   ItemWriter<TransactionCategoryEntity> transactionCategoryWriter) {
        return new StepBuilder("categorizationStep", jobRepository)
                .<TransactionEntity, TransactionCategoryEntity>chunk(50, transactionManager)
                .reader(transactionReader)
                .processor(processor)
                .writer(transactionCategoryWriter)
                .build();
    }

    /**
     * Reader paginado — lê transações do extrato que ainda não foram categorizadas.
     * @StepScope permite injeção do parâmetro statementId via late binding.
     */
    @Bean
    @StepScope
    public JpaPagingItemReader<TransactionEntity> transactionReader(
            EntityManagerFactory entityManagerFactory,
            @Value("#{jobParameters['statementId']}") String statementId) {

        return new JpaPagingItemReaderBuilder<TransactionEntity>()
                .name("transactionReader")
                .entityManagerFactory(entityManagerFactory)
                .queryString("""
                        SELECT t FROM TransactionEntity t
                        WHERE t.statementId = :statementId
                        AND NOT EXISTS (
                            SELECT tc FROM TransactionCategoryEntity tc
                            WHERE tc.transactionId = t.id
                        )
                        ORDER BY t.date ASC
                        """)
                .parameterValues(Map.of("statementId", UUID.fromString(statementId)))
                .pageSize(50)
                .build();
    }

    /**
     * Writer customizado — salva apenas itens não-nulos (o processor retorna null para pular itens).
     */
    @Bean
    public ItemWriter<TransactionCategoryEntity> transactionCategoryWriter(
            TransactionCategoryJpaRepository repository) {
        return chunk -> {
            var nonNull = chunk.getItems().stream()
                    .filter(item -> item != null)
                    .toList();
            if (!nonNull.isEmpty()) {
                repository.saveAll(nonNull);
            }
        };
    }
}
