package com.budgetlens.infrastructure.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/**
 * Utilitário para extrair informações do usuário autenticado via SecurityContext.
 *
 * ATENÇÃO: Atualmente retorna um UUID placeholder. A implementação real
 * virá no próximo passo (JWT filter) que populará o SecurityContext com
 * o userId extraído do token.
 */
public final class SecurityContextUtils {

    private SecurityContextUtils() {}

    /**
     * Retorna o UUID do usuário autenticado extraído do JWT.
     * O JwtAuthenticationFilter popula o Authentication.getName() com o userId.
     */
    public static UUID getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            throw new IllegalStateException("Usuário não autenticado");
        }
        try {
            return UUID.fromString(auth.getName());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("ID do usuário no token não é um UUID válido: " + auth.getName());
        }
    }
}
