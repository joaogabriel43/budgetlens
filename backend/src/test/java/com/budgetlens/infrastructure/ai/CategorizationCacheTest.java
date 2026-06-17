package com.budgetlens.infrastructure.ai;

import com.budgetlens.domain.model.TransactionCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CategorizationCache")
class CategorizationCacheTest {

    private CategorizationCache cache;

    @BeforeEach
    void setUp() {
        cache = new CategorizationCache();
    }

    @Test
    @DisplayName("Cache MISS na primeira chamada — supplier é executado")
    void getOrCompute_cacheMiss_executesSupplier() {
        AtomicInteger callCount = new AtomicInteger(0);

        CategoryResult result = cache.getOrCompute("iFood Pedido 123", () -> {
            callCount.incrementAndGet();
            return "Alimentação";
        });

        assertThat(result.categoryName()).isEqualTo("Alimentação");
        assertThat(result.source()).isEqualTo(TransactionCategory.Source.AI);
        assertThat(callCount.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("Cache HIT na segunda chamada — supplier não é executado novamente")
    void getOrCompute_cacheHit_doesNotCallSupplierAgain() {
        AtomicInteger callCount = new AtomicInteger(0);

        cache.getOrCompute("iFood Pedido 123", () -> {
            callCount.incrementAndGet();
            return "Alimentação";
        });

        // Segunda chamada com mesma descrição
        CategoryResult second = cache.getOrCompute("iFood Pedido 123", () -> {
            callCount.incrementAndGet();
            return "Outro resultado";
        });

        assertThat(second.categoryName()).isEqualTo("Alimentação"); // retorna o valor cacheado
        assertThat(second.source()).isEqualTo(TransactionCategory.Source.AI_CACHED);
        assertThat(callCount.get()).isEqualTo(1); // só chamou uma vez
    }

    @Test
    @DisplayName("Normalização: 'IFOOD*PEDIDO123' e 'IFOOD*PEDIDO456' mapeiam para a mesma chave")
    void getOrCompute_normalizedDescriptions_shareCache() {
        AtomicInteger callCount = new AtomicInteger(0);

        cache.getOrCompute("IFOOD*PEDIDO123", () -> {
            callCount.incrementAndGet();
            return "Alimentação";
        });

        // Mesma descrição base, pedido diferente → deve usar o cache
        CategoryResult second = cache.getOrCompute("IFOOD*PEDIDO456", () -> {
            callCount.incrementAndGet();
            return "Outro";
        });

        assertThat(second.categoryName()).isEqualTo("Alimentação");
        assertThat(second.source()).isEqualTo(TransactionCategory.Source.AI_CACHED);
        assertThat(callCount.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("Normalização: case insensitive — 'UBER' e 'uber' mapeiam para a mesma chave")
    void getOrCompute_caseInsensitive_shareCache() {
        AtomicInteger callCount = new AtomicInteger(0);

        cache.getOrCompute("UBER VIAGEM", () -> {
            callCount.incrementAndGet();
            return "Transporte";
        });

        CategoryResult second = cache.getOrCompute("uber viagem", () -> {
            callCount.incrementAndGet();
            return "Outro";
        });

        assertThat(second.source()).isEqualTo(TransactionCategory.Source.AI_CACHED);
        assertThat(callCount.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("Descrições completamente diferentes não compartilham cache")
    void getOrCompute_differentDescriptions_doNotShareCache() {
        AtomicInteger callCount = new AtomicInteger(0);

        cache.getOrCompute("iFood", () -> {
            callCount.incrementAndGet();
            return "Alimentação";
        });

        cache.getOrCompute("Uber", () -> {
            callCount.incrementAndGet();
            return "Transporte";
        });

        assertThat(callCount.get()).isEqualTo(2);
        assertThat(cache.size()).isEqualTo(2);
    }

    @Test
    @DisplayName("clear() esvazia o cache — próxima chamada faz miss")
    void clear_removesAllEntries() {
        cache.getOrCompute("iFood", () -> "Alimentação");
        assertThat(cache.size()).isEqualTo(1);

        cache.clear();

        AtomicInteger callCount = new AtomicInteger(0);
        cache.getOrCompute("iFood", () -> {
            callCount.incrementAndGet();
            return "Alimentação";
        });

        assertThat(callCount.get()).isEqualTo(1); // miss após clear
    }
}
