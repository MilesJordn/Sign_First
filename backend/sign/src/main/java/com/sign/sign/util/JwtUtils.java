package com.sign.sign.util;

import com.sign.sign.exception.*;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.time.Duration;
import java.util.Date;
import java.util.Map;

@Component
public class JwtUtils {

    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);

    @Value("${jwt.secret}")
    private String jwtSecretRaw; // Base64 / Base64URL recommandé. Fallback: texte >= 64 octets (dev)

    @Value("${jwt.expirationMs}")
    private long jwtExpirationMs;

    @Value("${jwt.refreshExpirationMs}")
    private long jwtRefreshExpirationMs;

    private volatile Key signingKey;
    private volatile JwtParser jwtParser;

    // -------------------- INIT --------------------

    @PostConstruct
    void init() {
        if (!StringUtils.hasText(jwtSecretRaw)) {
            throw new IllegalStateException("jwt.secret manquant (Base64 / Base64URL / texte)");
        }

        byte[] keyBytes = decodeSecret(jwtSecretRaw.trim());

        // HS512 = 512 bits = 64 octets minimum
        if (keyBytes.length < 64) {
            throw new IllegalStateException(
                    "jwt.secret trop court: HS512 requiert ≥ 64 octets après décodage. " +
                            "Générez un secret: `openssl rand -base64 64`."
            );
        }

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.jwtParser = Jwts.parserBuilder()
                .setSigningKey(this.signingKey)
                .setAllowedClockSkewSeconds(Duration.ofSeconds(30).getSeconds())
                .build();

        logger.info("JwtUtils initialisé (HS512, skew=30s).");
    }

    /**
     * Tente Base64, puis Base64URL ; sinon traite comme UTF-8 (dev only).
     */
    private byte[] decodeSecret(String raw) {
        // 1) Base64 standard
        try {
            return Decoders.BASE64.decode(raw);
        } catch (Exception ignore) {
        }
        // 2) Base64URL (accepte '-' et '_')
        try {
            return Decoders.BASE64URL.decode(raw);
        } catch (Exception ignore) {
        }
        // 3) Texte brut (UTF-8) – non recommandé en prod
        logger.warn("jwt.secret n'est ni Base64 ni Base64URL valide. Utilisation comme texte brut (UTF-8).");
        return raw.getBytes(StandardCharsets.UTF_8);
    }

    // -------------------- BUILDERS --------------------

    /** Génère un access token (email + role). */
    public String generateJwtToken(String email, String role) {
        if (!StringUtils.hasText(email)) {
            throw new IllegalArgumentException("Email requis pour générer un JWT");
        }
        Date now = new Date();
        Date exp = new Date(now.getTime() + jwtExpirationMs);

        return Jwts.builder()
                .setSubject(email)
                .addClaims(Map.of(
                        "role", role,
                        "token_type", "access"
                ))
                .setIssuedAt(now)
                .setExpiration(exp)
                .signWith(signingKey, SignatureAlgorithm.HS512)
                .compact();
    }

    /** Génère un refresh token (email + role + token_type=refresh). */
    public String generateRefreshToken(String email, String role) {
        if (!StringUtils.hasText(email)) {
            throw new IllegalArgumentException("Email requis pour générer un refresh token");
        }
        Date now = new Date();
        Date exp = new Date(now.getTime() + jwtRefreshExpirationMs);

        return Jwts.builder()
                .setSubject(email)
                .addClaims(Map.of(
                        "role", role,
                        "token_type", "refresh"
                ))
                .setIssuedAt(now)
                .setExpiration(exp)
                .signWith(signingKey, SignatureAlgorithm.HS512)
                .compact();
    }

    // -------------------- EXTRACTION REQUÊTE --------------------

    /**
     * Récupère le token depuis Authorization: Bearer <token>, tolérant aux doublons/espaces.
     */
    public String getTokenFromRequest(HttpServletRequest request) {
        if (request == null) return null;
        String auth = request.getHeader("Authorization");
        if (!StringUtils.hasText(auth)) return null;

        auth = auth.trim();

        // Supprime 1 ou 2 préfixes "Bearer"
        if (auth.regionMatches(true, 0, "Bearer", 0, 6)) {
            auth = auth.substring(6).trim();
        }
        if (auth.regionMatches(true, 0, "Bearer", 0, 6)) {
            auth = auth.substring(6).trim();
        }

        // Supprime tous espaces/retours éventuels dans le token
        auth = auth.replaceAll("\\s+", "");

        return auth.isEmpty() ? null : auth;
    }

    // -------------------- VALIDATION / PARSING --------------------

    /** Valide un JWT et lève des exceptions custom si invalide. */
    public boolean validateJwtToken(String token) {
        if (!StringUtils.hasText(token)) return false;
        try {
            jwtParser.parseClaimsJws(token);
            return true;
        } catch (ExpiredJwtException e) {
            logger.warn("JWT expiré");
            throw new JwtExpiredException("Le token a expiré");
        } catch (UnsupportedJwtException e) {
            logger.warn("JWT non supporté");
            throw new JwtUnsupportedException("Le token n'est pas supporté");
        } catch (MalformedJwtException e) {
            logger.warn("JWT mal formé");
            throw new JwtMalformedException("Le token est mal formé");
        } catch (SignatureException e) {
            logger.warn("Signature JWT invalide");
            throw new JwtInvalidSignatureException("La signature du token est invalide");
        } catch (IllegalArgumentException e) {
            logger.warn("Argument invalide lors de la validation du JWT");
            throw new JwtIllegalArgumentException("Argument invalide dans le token");
        } catch (Exception e) {
            logger.error("Erreur inconnue lors de la validation du JWT", e);
            throw new JwtGenericException("Erreur inconnue lors de la validation du token");
        }
    }

    private Claims getClaimsFromJwtToken(String token) {
        try {
            return jwtParser.parseClaimsJws(token).getBody();
        } catch (ExpiredJwtException e) {
            throw new JwtExpiredException("Le token a expiré");
        } catch (UnsupportedJwtException e) {
            throw new JwtUnsupportedException("Le token n'est pas supporté");
        } catch (MalformedJwtException e) {
            throw new JwtMalformedException("Le token est mal formé");
        } catch (SignatureException e) {
            throw new JwtInvalidSignatureException("La signature du token est invalide");
        } catch (IllegalArgumentException e) {
            throw new JwtIllegalArgumentException("Argument invalide dans le token");
        } catch (Exception e) {
            throw new JwtGenericException("Erreur inconnue lors de l'extraction du token");
        }
    }

    // -------------------- GETTERS DE CLAIMS --------------------

    public String getEmailFromJwtToken(String token) {
        return getClaimsFromJwtToken(token).getSubject();
    }

    public String getRoleFromJwtToken(String token) {
        return getClaimsFromJwtToken(token).get("role", String.class);
    }

    public String getTokenTypeFromJwtToken(String token) {
        return getClaimsFromJwtToken(token).get("token_type", String.class);
    }

    public boolean isRefreshToken(String token) {
        return "refresh".equals(getTokenTypeFromJwtToken(token));
    }

    // -------------------- REFRESH --------------------

    /** Rafraîchit un access token à partir d’un refresh token valide. */
    public String refreshJwtToken(String refreshToken) {
        validateJwtToken(refreshToken);
        if (!isRefreshToken(refreshToken)) {
            throw new JwtIllegalArgumentException("Le token fourni n'est pas un refresh token");
        }
        String email = getEmailFromJwtToken(refreshToken);
        String role = getRoleFromJwtToken(refreshToken);
        if (!StringUtils.hasText(email)) {
            throw new JwtIllegalArgumentException("Email manquant dans le refresh token");
        }
        return generateJwtToken(email, role);
    }
}
