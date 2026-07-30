package com.budgetlens.infrastructure.ai;

import com.budgetlens.infrastructure.config.OpenAIProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.List;

/**
 * Cliente HTTP para a API da OpenAI — categoriza transações financeiras via LLM.
 *
 * Configuração: model=gpt-4o-mini, temperature=0, max_tokens=20
 * Retry: máx 3 tentativas com backoff de 1s em caso de rate limit (429).
 *
 * Regras de segurança (CLAUDE.md):
 * - NUNCA logar a API key
 * - NUNCA logar headers de requisição que contenham Authorization
 */
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.time.Duration;

@Component
public class OpenAIClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAIClient.class);

    private final RestClient restClient;
    private final OpenAIProperties properties;

    public OpenAIClient(RestClient.Builder restClientBuilder, OpenAIProperties properties) {
        this.properties = properties;
        
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        if (properties.api().timeoutMs() != null) {
            requestFactory.setReadTimeout(Duration.ofMillis(properties.api().timeoutMs()));
        }

        // API key configurada via propriedade — nunca logar
        this.restClient = restClientBuilder
                .requestFactory(requestFactory)
                .baseUrl(properties.api().baseUrl())
                .defaultHeader("Authorization", "Bearer " + properties.api().key())
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    /**
     * Envia um prompt livre para a LLM e retorna o texto gerado.
     * Usado pelo InsightGeneratorService para gerar insights financeiros.
     *
     * @param prompt texto completo do prompt
     * @return resposta textual da LLM
     */
    public String generateText(String prompt) {
        ChatRequest request = new ChatRequest(
                properties.model(),
                List.of(new ChatRequest.Message("user", prompt)),
                0.3,    // ADR-004: 0.3 para insights mais consistentes e determinísticos
                500     // ADR-004: max 500 tokens para controlar custo
        );
        return executeWithRetry(request);
    }

    /**
     * Categoriza uma transação usando a LLM.
     *
     * @param description descrição da transação
     * @param categories  lista de categorias válidas
     * @return nome da categoria retornado pela LLM (validado contra a lista)
     */
    public String categorize(String description, List<String> categories) {
        String prompt = buildPrompt(description, categories);
        ChatRequest request = new ChatRequest(
                properties.model(),
                List.of(new ChatRequest.Message("user", prompt)),
                properties.temperature(),
                properties.maxTokens()
        );

        String rawResponse = executeWithRetry(request);
        return validateCategory(rawResponse.trim(), categories);
    }

    private String executeWithRetry(ChatRequest request) {
        int maxAttempts = properties.retry().maxAttempts();
        long backoffMs = properties.retry().backoffMs();

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                ChatResponse response = restClient.post()
                        .uri("/chat/completions")
                        .body(request)
                        .retrieve()
                        .body(ChatResponse.class);

                if (response == null || response.choices() == null || response.choices().isEmpty()) {
                    log.warn("Resposta vazia da OpenAI na tentativa {}/{}", attempt, maxAttempts);
                    return "Outros";
                }

                return response.choices().get(0).message().content().trim();

            } catch (RestClientResponseException ex) {
                if (ex.getStatusCode().value() == 429 && attempt < maxAttempts) {
                    log.warn("Rate limit OpenAI (tentativa {}/{}). Aguardando {}ms...", attempt, maxAttempts, backoffMs);
                    sleep(backoffMs);
                } else {
                    log.error("Erro na API OpenAI após {} tentativas: HTTP {}", attempt, ex.getStatusCode().value());
                    return "Outros";
                }
            } catch (Exception ex) {
                log.error("Erro inesperado ao chamar OpenAI (tentativa {}/{}): {}", attempt, maxAttempts, ex.getMessage());
                if (attempt == maxAttempts) return "Outros";
                sleep(backoffMs);
            }
        }
        return "Outros";
    }

    /**
     * Valida que a categoria retornada pela LLM está na lista de categorias válidas.
     * Se não estiver, retorna "Outros" como fallback.
     */
    private String validateCategory(String rawResponse, List<String> validCategories) {
        return validCategories.stream()
                .filter(cat -> cat.equalsIgnoreCase(rawResponse))
                .findFirst()
                .orElseGet(() -> {
                    log.warn("LLM retornou categoria inválida '{}'. Usando fallback 'Outros'.", rawResponse);
                    return "Outros";
                });
    }

    private String buildPrompt(String description, List<String> categories) {
        return String.format(
                "You are a financial transaction categorizer. " +
                "Given this transaction description: '%s', " +
                "classify it into exactly ONE of these categories: %s. " +
                "Respond with ONLY the category name, nothing else.",
                description,
                String.join(", ", categories)
        );
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ─── Request / Response models ────────────────────────────────────────────

    record ChatRequest(
            String model,
            List<Message> messages,
            double temperature,
            @JsonProperty("max_tokens") int maxTokens
    ) {
        record Message(String role, String content) {}
    }

    record ChatResponse(List<Choice> choices) {
        record Choice(Message message) {
            record Message(String content) {}
        }
    }
}
