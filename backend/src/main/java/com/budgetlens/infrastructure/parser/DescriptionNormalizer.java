package com.budgetlens.infrastructure.parser;

/**
 * Utilitário de normalização de descrição de transação.
 *
 * Usado como chave no cache de categorização e nos padrões de correção do usuário.
 * Garante que "IFOOD*PEDIDO123" e "IFOOD*PEDIDO456" sejam tratados como o mesmo padrão "ifood".
 *
 * Regra documentada no CLAUDE.md — seção Normalização de padrões de aprendizado.
 */
public final class DescriptionNormalizer {

    private DescriptionNormalizer() {}

    /**
     * Normaliza uma descrição de transação para uso como chave de cache/aprendizado.
     *
     * Passos:
     * 1. lowercase
     * 2. Remove sufixo alfanumérico após asterisco (ex: "IFOOD*ABC123" → "ifood")
     * 3. Colapsa espaços múltiplos
     * 4. trim
     */
    public static String normalize(String description) {
        if (description == null || description.isBlank()) {
            return "";
        }
        return description.toLowerCase()
                .replaceAll("\\*[a-z0-9]+", "")  // Remove sufixo após asterisco
                .replaceAll("\\d+", "")           // Remove sequências numéricas isoladas
                .replaceAll("\\s+", " ")
                .trim();
    }
}
