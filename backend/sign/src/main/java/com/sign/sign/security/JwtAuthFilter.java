// src/main/java/com/sign/sign/security/JwtAuthFilter.java
package com.sign.sign.security;

import com.sign.sign.util.JwtUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Filtre qui valide le JWT pour les endpoints protégés.
 * - Gère les requêtes CORS preflight (OPTIONS)
 * - Exclut les routes publiques (auth, static, uploads, swagger si besoin)
 * - Si token OK: ajoute request.setAttribute("jwtEmail", email) pour réutilisation côté contrôleur
 */
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    // Routes à ignorer par l'auth
    private static final List<String> PUBLIC_PATTERNS = List.of(
            "/api/auth/**",
            "/uploads/**",
            "/actuator/health",
            "/swagger-ui/**",
            "/v3/api-docs/**"
    );

    public JwtAuthFilter(JwtUtils jwtUtils) {
        this.jwtUtils = jwtUtils;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        // Laisser passer les preflight CORS
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        // Exclusions publiques
        for (String pattern : PUBLIC_PATTERNS) {
            if (pathMatcher.match(pattern, path)) return true;
        }
        return false;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // Préflight déjà ignoré par shouldNotFilter, on traite seulement les protégés
        String token = jwtUtils.getTokenFromRequest(request);

        if (!StringUtils.hasText(token)) {
            // 401: pas de token
            unauthorized(response, "Jeton d’authentification manquant");
            return;
        }

        try {
            // Valide signature + expiration ; lève des exceptions custom en cas d’erreur
            jwtUtils.validateJwtToken(token);

            // Récupère les infos utiles
            String email = jwtUtils.getEmailFromJwtToken(token);
            // (Optionnel) role si besoin:
            // String role = jwtUtils.getRoleFromJwtToken(token);

            if (!StringUtils.hasText(email)) {
                unauthorized(response, "Email introuvable dans le token");
                return;
            }

            // Expose l'email pour les contrôleurs
            request.setAttribute("jwtEmail", email);

            filterChain.doFilter(request, response);
        } catch (RuntimeException ex) {
            // Toute exception JWT custom => 401 propre
            unauthorized(response, ex.getMessage());
        }
    }

    private void unauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("text/plain; charset=UTF-8");
        response.getOutputStream().write(message.getBytes(StandardCharsets.UTF_8));
    }
}
