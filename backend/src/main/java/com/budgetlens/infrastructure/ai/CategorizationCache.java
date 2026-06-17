package com.budgetlens.infrastructure.ai;

import com.budgetlens.infrastructure.parser.DescriptionNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Cache em memória para resultados de categorização por IA.
 *
 * Chave: descrição normalizada da transação (via DescriptionNormalizer)
 * Valor: nome da categoria retornado pela LLM
 *
 * Evita chamadas redundantes à OpenAI para transações com descrições equivalentes.
 * Ex: "IFOOD*PEDIDO123" e "IFOOD*PEDIDO456" → mesma chave "ifood" → uma chamada só.
 *
 * Conforme ADR-002: cache em memória para o MVP, sem persistência entre reinicializações.
 */
@Component
public class CategorizationCache {

    private static final Logger log = LoggerFactory.getLogger(CategorizationCache.class);

    private final ConcurrentHashMap<String, String> cache = new ConcurrentHashMap<>();

    /**
     * Retorna a categoria do cache se disponível; caso contrário, executa o supplier e armazena.
     *
     * @param description descrição bruta da transação
     * @param apiCall     chamada à API (executada apenas em cache miss)
     * @return CategoryResult com a categoria e a origem (AI ou AI_CACHED)
     */
    public CategoryResult getOrCompute(String description, Supplier<String> apiCall) {
        String key = DescriptionNormalizer.normalize(description);

        String cached = cache.get(key);
        if (cached != null) {
            log.debug("Cache HIT para chave '{}'", key);
            return CategoryResult.fromCache(cached);
        }

        log.debug("Cache MISS para chave '{}' — chamando API", key);
        String result = apiCall.get();
        cache.put(key, result);
        return CategoryResult.fromAI(result);
    }

    public int size() {
        return cache.size();
    }

    /** Limpa o cache — útil para testes. */
    public void clear() {
        cache.clear();
    }
}
