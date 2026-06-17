package com.budgetlens.application.service;

import com.budgetlens.domain.model.Statement;
import com.budgetlens.domain.model.Transaction;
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
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("InsightGeneratorService")
@ExtendWith(MockitoExtension.class)
class InsightGeneratorServiceTest {

    @Mock private OpenAIClient openAIClient;
    @Mock private TransactionJpaRepository transactionJpaRepository;
    @Mock private TransactionCategoryJpaRepository transactionCategoryJpaRepository;
    @Mock private CategoryJpaRepository categoryJpaRepository;
    @Mock private InsightJpaRepository insightJpaRepository;
    @Mock private StatementJpaRepository statementJpaRepository;

    private InsightGeneratorService service;

    private final UUID statementId = UUID.randomUUID();
    private final UUID categoryId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new InsightGeneratorService(
                openAIClient,
                transactionJpaRepository,
                transactionCategoryJpaRepository,
                categoryJpaRepository,
                insightJpaRepository,
                statementJpaRepository,
                new ObjectMapper()
        );
    }

    @Test
    @DisplayName("generateInsights — persiste 3 insights quando LLM retorna JSON válido")
    void generateInsights_validJsonResponse_savesThreeInsights() {
        stubTransactions();
        String jsonResponse = "[\"Você gastou 60% com Alimentação\", " +
                "\"Seu saldo final foi positivo\", " +
                "\"iFood representa 40% dos seus gastos\"]";
        when(openAIClient.generateText(anyString())).thenReturn(jsonResponse);

        service.generateInsights(statementId);

        ArgumentCaptor<List<InsightEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(insightJpaRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(3);
        verify(statementJpaRepository).updateStatus(statementId, Statement.Status.INSIGHTS_READY);
    }

    @Test
    @DisplayName("generateInsights — JSON com texto extra ao redor do array é parseado corretamente")
    void generateInsights_jsonWithSurroundingText_parsesCorrectly() {
        stubTransactions();
        String responseWithText = "Here are your insights:\n" +
                "[\"Insight 1\", \"Insight 2\"]\nHope that helps!";
        when(openAIClient.generateText(anyString())).thenReturn(responseWithText);

        service.generateInsights(statementId);

        ArgumentCaptor<List<InsightEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(insightJpaRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(2);
    }

    @Test
    @DisplayName("generateInsights — LLM retorna texto sem JSON, usa fallback por linha")
    void generateInsights_nonJsonResponse_usesLineSplitFallback() {
        stubTransactions();
        String fallbackResponse = "- Você gastou muito\n- Reduza gastos com lazer\n- Economize mais";
        when(openAIClient.generateText(anyString())).thenReturn(fallbackResponse);

        service.generateInsights(statementId);

        ArgumentCaptor<List<InsightEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(insightJpaRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(3);
    }

    @Test
    @DisplayName("generateInsights — LLM lança exceção, salva insight de erro genérico")
    void generateInsights_llmThrowsException_savesGenericErrorInsight() {
        stubTransactions();
        when(openAIClient.generateText(anyString())).thenThrow(new RuntimeException("timeout"));

        service.generateInsights(statementId);

        ArgumentCaptor<List<InsightEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(insightJpaRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(1);
        assertThat(captor.getValue().get(0).getContent())
                .contains("Não foi possível gerar insights");
    }

    @Test
    @DisplayName("generateInsights — sem transações, não chama LLM e não salva nada")
    void generateInsights_noTransactions_doesNotCallLLM() {
        when(transactionJpaRepository.findAllByStatementId(statementId)).thenReturn(List.of());

        service.generateInsights(statementId);

        verifyNoInteractions(openAIClient);
        verify(insightJpaRepository, never()).saveAll(any());
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private void stubTransactions() {
        TransactionEntity debit = buildTransaction(Transaction.Type.DEBIT, "50.00");
        TransactionEntity credit = buildTransaction(Transaction.Type.CREDIT, "3000.00");

        when(transactionJpaRepository.findAllByStatementId(statementId))
                .thenReturn(List.of(debit, credit));

        CategoryEntity cat = new CategoryEntity();
        cat.setId(categoryId);
        cat.setName("Alimentação");

        when(categoryJpaRepository.findAll()).thenReturn(List.of(cat));

        TransactionCategoryEntity tc = new TransactionCategoryEntity();
        tc.setTransactionId(debit.getId());
        tc.setCategoryId(categoryId);

        when(transactionCategoryJpaRepository.findAllByStatementId(statementId))
                .thenReturn(List.of(tc));
    }

    private TransactionEntity buildTransaction(Transaction.Type type, String amount) {
        var t = new TransactionEntity();
        t.setId(UUID.randomUUID());
        t.setStatementId(statementId);
        t.setDescription("Descrição teste");
        t.setDate(LocalDate.of(2026, 3, 15));
        t.setAmount(new BigDecimal(amount));
        t.setTransactionType(type);
        return t;
    }
}
