package com.budgetlens.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propriedades de configuração da OpenAI — lidas do application.yml.
 *
 * Seção openai:
 *   api.key, api.base-url, model, max-tokens, temperature, retry.*
 */
@ConfigurationProperties(prefix = "openai")
public record OpenAIProperties(
        Api api,
        String model,
        Integer maxTokens,
        Double temperature,
        Retry retry
) {
    public record Api(String key, String baseUrl, Long timeoutMs) {}

    public record Retry(Integer maxAttempts, Long backoffMs) {}
}
