package com.budgetlens.infrastructure.batch;

import com.budgetlens.application.service.UserCorrectionService;
import com.budgetlens.domain.model.TransactionCategory;
import com.budgetlens.infrastructure.ai.CategorizationCache;
import com.budgetlens.infrastructure.ai.CategoryResult;
import com.budgetlens.infrastructure.ai.OpenAIClient;
import com.budgetlens.infrastructure.persistence.entity.CategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.StatementEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionCategoryEntity;
import com.budgetlens.infrastructure.persistence.entity.TransactionEntity;
import com.budgetlens.infrastructure.persistence.jpa.CategoryJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.StatementJpaRepository;
import com.budgetlens.infrastructure.persistence.jpa.TransactionCategoryJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@DisplayName("CategorizationProcessor")
@ExtendWith(MockitoExtension.class)
class CategorizationProcessorTest {

    @Mock private OpenAIClient openAIClient;
    @Mock private CategoryJpaRepository categoryRepository;
    @Mock private TransactionCategoryJpaRepository transactionCategoryRepository;
    @Mock private StatementJpaRepository statementJpaRepository;
    @Mock private UserCorrectionService userCorrectionService;
    
    @Mock private org.springframework.data.redis.core.StringRedisTemplate redisTemplate;
    @Mock private org.springframework.data.redis.core.ValueOperations<String, String> valueOperations;

    private CategorizationCache cache;
    private CategorizationProcessor processor;

    private static final UUID CATEGORY_FOOD_ID = UUID.randomUUID();
    private static final UUID CATEGORY_OTHERS_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        java.util.Map<String, String> redisMock = new java.util.HashMap<>();
        
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        
        lenient().when(valueOperations.get(anyString())).thenAnswer(invocation -> 
            redisMock.get(invocation.getArgument(0))
        );
        
        lenient().doAnswer(invocation -> {
            redisMock.put(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(valueOperations).set(anyString(), anyString(), any(java.time.Duration.class));

        cache = new CategorizationCache(redisTemplate);
        processor = new CategorizationProcessor(openAIClient, cache, categoryRepository,
                transactionCategoryRepository, statementJpaRepository, userCorrectionService);

        // Configura categorias do sistema
        var alimentacao = new CategoryEntity();
        alimentacao.setId(CATEGORY_FOOD_ID);
        alimentacao.setName("Alimentação");

        var outros = new CategoryEntity();
        outros.setId(CATEGORY_OTHERS_ID);
        outros.setName("Outros");

        when(categoryRepository.findAllByIsSystemTrue())
                .thenReturn(List.of(alimentacao, outros));

        // Por padrão, transação não está categorizada
        when(transactionCategoryRepository.findByTransactionId(any()))
                .thenReturn(Optional.empty());
    }

    @Test
    @DisplayName("Happy path — chama OpenAI e retorna TransactionCategoryEntity")
    void process_uncategorizedTransaction_callsApiAndReturnsCategoryEntity() {
        when(openAIClient.categorize(eq("iFood"), anyList()))
                .thenReturn("Alimentação");

        TransactionCategoryEntity result = processor.process(buildTransaction("iFood"));

        assertThat(result).isNotNull();
        assertThat(result.getCategoryId()).isEqualTo(CATEGORY_FOOD_ID);
        assertThat(result.getSource()).isEqualTo(TransactionCategory.Source.AI);
        verify(openAIClient, times(1)).categorize(any(), any());
    }

    @Test
    @DisplayName("Cache HIT — OpenAI não é chamado na segunda transação com mesma descrição")
    void process_cacheHit_doesNotCallApiAgain() {
        when(openAIClient.categorize(anyString(), anyList())).thenReturn("Alimentação");

        // Primeira transação — popula o cache
        processor.process(buildTransaction("IFOOD*PEDIDO123"));

        // Segunda transação com mesma descrição base — deve usar cache
        TransactionCategoryEntity result = processor.process(buildTransaction("IFOOD*PEDIDO456"));

        assertThat(result).isNotNull();
        assertThat(result.getCategoryId()).isEqualTo(CATEGORY_FOOD_ID);
        assertThat(result.getSource()).isEqualTo(TransactionCategory.Source.AI_CACHED);

        // OpenAI chamada apenas uma vez (para a primeira transação)
        verify(openAIClient, times(1)).categorize(any(), any());
    }

    @Test
    @DisplayName("LLM retorna categoria inválida — usa fallback 'Outros'")
    void process_invalidCategoryFromLLM_usesFallbackOthers() {
        when(openAIClient.categorize(anyString(), anyList()))
                .thenReturn("CategoriaQueNaoExiste");

        TransactionCategoryEntity result = processor.process(buildTransaction("Transação desconhecida"));

        assertThat(result).isNotNull();
        assertThat(result.getCategoryId()).isEqualTo(CATEGORY_OTHERS_ID);
    }

    @Test
    @DisplayName("Transação já categorizada → processor retorna null (item pulado)")
    void process_alreadyCategorized_returnsNull() {
        var existing = new TransactionCategoryEntity();
        existing.setSource(TransactionCategory.Source.USER_CORRECTION);
        when(transactionCategoryRepository.findByTransactionId(any()))
                .thenReturn(Optional.of(existing));

        TransactionCategoryEntity result = processor.process(buildTransaction("qualquer"));

        assertThat(result).isNull();
        verifyNoInteractions(openAIClient);
    }

    @Test
    @DisplayName("OpenAI lança exceção — usa fallback 'Outros'")
    void process_openAIThrowsException_usesFallbackOthers() {
        when(openAIClient.categorize(anyString(), anyList()))
                .thenThrow(new RuntimeException("API indisponível"));

        TransactionCategoryEntity result = processor.process(buildTransaction("Netflix"));

        // Não deve propagar a exceção — deve usar fallback
        assertThat(result).isNotNull();
        assertThat(result.getCategoryId()).isEqualTo(CATEGORY_OTHERS_ID);
    }

    // ─── Helpers ────────────────────────────────────────────────────────────

    private TransactionEntity buildTransaction(String description) {
        var t = new TransactionEntity();
        t.setId(UUID.randomUUID());
        t.setStatementId(UUID.randomUUID());
        t.setDescription(description);
        t.setDate(LocalDate.now());
        t.setAmount(new BigDecimal("50.00"));
        t.setTransactionType(com.budgetlens.domain.model.Transaction.Type.DEBIT);
        return t;
    }
}
