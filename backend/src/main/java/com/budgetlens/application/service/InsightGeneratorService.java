package com.budgetlens.application.service;

import com.budgetlens.domain.model.Statement;
import com.budgetlens.infrastructure.ai.OpenAIClient;
import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.InsightEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import com.budgetlens.infrastructure.persistence.jpa.CategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.InsightJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.StatementJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionJpaRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Serviço de geração de insights financeiros via LLM.
 *
 * Fluxo:
 * 1. Carrega transações categorizadas do extrato
 * 2. Constrói resumo estatístico (sem dados sensíveis)
 * 3. Envia para OpenAI solicitando 3-5 insights em PT-BR
 * 4. Persiste os insights na tabela insights
 * 5. Atualiza o status do Statement para INSIGHTS_READY
 *
 * Acionado pelo StatementStatusListener ao final do CategorizationJob.
 */
@Service
public class InsightGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(InsightGeneratorService.class);
    private static final String INSIGHT_TYPE = "FINANCIAL_INSIGHT";

    private final OpenAIClient openAIClient;
    private final TransactionJpaRepository transactionJpaRepository;
    private final TransactionCategoryJpaRepository transactionCategoryJpaRepository;
    private final CategoryJpaRepository categoryJpaRepository;
    private final InsightJpaRepository insightJpaRepository;
    private final StatementJpaRepository statementJpaRepository;
    private final ObjectMapper objectMapper;

    public InsightGeneratorService(OpenAIClient openAIClient,
                                   TransactionJpaRepository transactionJpaRepository,
                                   TransactionCategoryJpaRepository transactionCategoryJpaRepository,
                                   CategoryJpaRepository categoryJpaRepository,
                                   InsightJpaRepository insightJpaRepository,
                                   StatementJpaRepository statementJpaRepository,
                                   ObjectMapper objectMapper) {
        this.openAIClient = openAIClient;
        this.transactionJpaRepository = transactionJpaRepository;
        this.transactionCategoryJpaRepository = transactionCategoryJpaRepository;
        this.categoryJpaRepository = categoryJpaRepository;
        this.insightJpaRepository = insightJpaRepository;
        this.statementJpaRepository = statementJpaRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void generateInsights(UUID statementId) {
        log.info("Gerando insights para statementId={}", statementId);

        List<TransactionEntity> transactions = transactionJpaRepository.findAllByStatementId(statementId);
        if (transactions.isEmpty()) {
            log.warn("Nenhuma transação encontrada para statementId={} — insights não gerados", statementId);
            return;
        }

        String summary = buildFinancialSummary(statementId, transactions);
        String period = resolvePeriod(transactions);

        List<String> insightTexts = callOpenAIForInsights(summary, period);

        // Apaga insights anteriores (geração é idempotente)
        insightJpaRepository.deleteAllByStatementId(statementId);

        List<InsightEntity> entities = insightTexts.stream()
                .filter(text -> text != null && !text.isBlank())
                .map(text -> {
                    var entity = new InsightEntity();
                    entity.setStatementId(statementId);
                    entity.setType(INSIGHT_TYPE);
                    entity.setContent(text.trim());
                    entity.setPeriod(period);
                    return entity;
                })
                .toList();

        insightJpaRepository.saveAll(entities);
        statementJpaRepository.updateStatus(statementId, Statement.Status.INSIGHTS_READY);

        log.info("{} insights gerados para statementId={}", entities.size(), statementId);
    }

    private String buildFinancialSummary(UUID statementId, List<TransactionEntity> transactions) {
        // Carrega categorias para enriquecer o resumo
        Map<UUID, String> categoryNames = categoryJpaRepository.findAll().stream()
                .collect(Collectors.toMap(CategoryEntity::getId, CategoryEntity::getName));

        Map<UUID, UUID> txCategory = transactionCategoryJpaRepository
                .findAllByStatementId(statementId).stream()
                .collect(Collectors.toMap(
                        TransactionCategoryEntity::getTransactionId,
                        TransactionCategoryEntity::getCategoryId,
                        (a, b) -> a // em caso de duplicata, mantém o primeiro
                ));

        BigDecimal totalIncome = transactions.stream()
                .filter(t -> t.getTransactionType().name().equals("CREDIT"))
                .map(TransactionEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalExpenses = transactions.stream()
                .filter(t -> t.getTransactionType().name().equals("DEBIT"))
                .map(TransactionEntity::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Gastos por categoria
        Map<String, BigDecimal> byCategory = transactions.stream()
                .filter(t -> t.getTransactionType().name().equals("DEBIT"))
                .collect(Collectors.groupingBy(
                        t -> {
                            UUID catId = txCategory.get(t.getId());
                            return catId != null ? categoryNames.getOrDefault(catId, "Outros") : "Outros";
                        },
                        Collectors.reducing(BigDecimal.ZERO, TransactionEntity::getAmount, BigDecimal::add)
                ));

        StringBuilder sb = new StringBuilder();
        sb.append("Receitas totais: R$ ").append(totalIncome).append(". ");
        sb.append("Gastos totais: R$ ").append(totalExpenses).append(". ");
        sb.append("Saldo: R$ ").append(totalIncome.subtract(totalExpenses)).append(". ");
        sb.append("Número de transações: ").append(transactions.size()).append(". ");
        sb.append("Gastos por categoria: ");
        byCategory.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .forEach(e -> sb.append(e.getKey()).append("=R$").append(e.getValue()).append(" "));

        return sb.toString();
    }

    private List<String> callOpenAIForInsights(String summary, String period) {
        String prompt = String.format(
                "Based on this financial summary for %s: %s\n\n" +
                "Generate 3 to 5 actionable financial insights in Brazilian Portuguese. " +
                "Be specific with numbers and percentages. " +
                "Format your response as a JSON array of strings only, like: " +
                "[\"insight 1\", \"insight 2\", \"insight 3\"]. " +
                "Respond ONLY with the JSON array, no additional text.",
                period, summary
        );

        try {
            String response = openAIClient.generateText(prompt);
            return parseJsonArray(response);
        } catch (Exception e) {
            log.error("Erro ao gerar insights via LLM: {}", e.getMessage());
            return List.of("Não foi possível gerar insights automáticos para este extrato.");
        }
    }

    private List<String> parseJsonArray(String response) {
        // Tenta parsear como JSON array
        try {
            String cleaned = response.trim();
            // Extrai o array JSON mesmo que haja texto ao redor
            int start = cleaned.indexOf('[');
            int end = cleaned.lastIndexOf(']');
            if (start >= 0 && end > start) {
                cleaned = cleaned.substring(start, end + 1);
            }
            return objectMapper.readValue(cleaned, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("Falha ao parsear JSON array de insights — usando split por linha: {}", e.getMessage());
            // Fallback: split por linha
            List<String> insights = new ArrayList<>();
            for (String line : response.split("\n")) {
                String cleaned = line.trim().replaceAll("^[\\-\\*\\d\\.\\s]+", "");
                if (!cleaned.isBlank()) {
                    insights.add(cleaned);
                }
            }
            return insights;
        }
    }

    private String resolvePeriod(List<TransactionEntity> transactions) {
        return transactions.stream()
                .map(TransactionEntity::getDate)
                .min(java.util.Comparator.naturalOrder())
                .map(d -> d.getMonth().getDisplayName(java.time.format.TextStyle.FULL,
                        new java.util.Locale("pt", "BR")) + "/" + d.getYear())
                .orElse("período desconhecido");
    }
}
