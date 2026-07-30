package com.budgetlens.infrastructure.ai;

import com.budgetlens.domain.model.TransactionCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("CategorizationCache")
@ExtendWith(MockitoExtension.class)
class CategorizationCacheTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private CategorizationCache cache;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        cache = new CategorizationCache(redisTemplate);
    }

    @Test
    @DisplayName("Cache MISS na primeira chamada — supplier é executado e valor vai pro Redis")
    void getOrCompute_cacheMiss_executesSupplier() {
        AtomicInteger callCount = new AtomicInteger(0);
        when(valueOperations.get(anyString())).thenReturn(null);

        CategoryResult result = cache.getOrCompute("iFood Pedido 123", () -> {
            callCount.incrementAndGet();
            return "Alimentação";
        });

        assertThat(result.categoryName()).isEqualTo("Alimentação");
        assertThat(result.source()).isEqualTo(TransactionCategory.Source.AI);
        assertThat(callCount.get()).isEqualTo(1);
        
        verify(valueOperations).set(eq("category_ai:ifood pedido"), eq("Alimentação"), any(Duration.class));
    }

    @Test
    @DisplayName("Cache HIT — supplier não é executado e valor é retornado do Redis")
    void getOrCompute_cacheHit_doesNotCallSupplierAgain() {
        AtomicInteger callCount = new AtomicInteger(0);
        when(valueOperations.get("category_ai:ifood pedido")).thenReturn("Alimentação");

        CategoryResult second = cache.getOrCompute("iFood Pedido 123", () -> {
            callCount.incrementAndGet();
            return "Outro resultado";
        });

        assertThat(second.categoryName()).isEqualTo("Alimentação");
        assertThat(second.source()).isEqualTo(TransactionCategory.Source.AI_CACHED);
        assertThat(callCount.get()).isEqualTo(0);
        
        verify(valueOperations, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("Normalização: fallback gracefully to AI se falhar")
    void getOrCompute_normalizedDescriptions_shareCache() {
        AtomicInteger callCount = new AtomicInteger(0);
        when(valueOperations.get("category_ai:uber trip")).thenReturn("Transporte");

        CategoryResult second = cache.getOrCompute("UBER TRIP", () -> {
            callCount.incrementAndGet();
            return "Outro";
        });

        assertThat(second.categoryName()).isEqualTo("Transporte");
        assertThat(second.source()).isEqualTo(TransactionCategory.Source.AI_CACHED);
        assertThat(callCount.get()).isEqualTo(0);
    }

}
