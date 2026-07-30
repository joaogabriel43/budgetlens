package com.budgetlens.infrastructure.ai;

import com.budgetlens.infrastructure.parser.DescriptionNormalizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import org.springframework.data.redis.core.StringRedisTemplate;
import java.time.Duration;

/**
 * Cache distribuído para resultados de categorização por IA.
 *
 * Chave: descrição normalizada da transação (via DescriptionNormalizer)
 * Valor: nome da categoria retornado pela LLM
 *
 * Evita chamadas redundantes à OpenAI para transações com descrições equivalentes.
 */
@Component
public class CategorizationCache {

    private static final Logger log = LoggerFactory.getLogger(CategorizationCache.class);
    private static final String CACHE_PREFIX = "category_ai:";
    private static final Duration CACHE_TTL = Duration.ofDays(7);

    private final StringRedisTemplate redisTemplate;

    public CategorizationCache(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Retorna a categoria do cache se disponível; caso contrário, executa o supplier e armazena.
     *
     * @param description descrição bruta da transação
     * @param apiCall     chamada à API (executada apenas em cache miss)
     * @return CategoryResult com a categoria e a origem (AI ou AI_CACHED)
     */
    public CategoryResult getOrCompute(String description, Supplier<String> apiCall) {
        String key = CACHE_PREFIX + DescriptionNormalizer.normalize(description);

        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            log.debug("Cache HIT para chave '{}'", key);
            return CategoryResult.fromCache(cached);
        }

        log.debug("Cache MISS para chave '{}' — chamando API", key);
        String result = apiCall.get();
        redisTemplate.opsForValue().set(key, result, CACHE_TTL);
        return CategoryResult.fromAI(result);
    }
}
