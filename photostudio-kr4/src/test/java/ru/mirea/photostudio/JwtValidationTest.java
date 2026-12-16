package ru.mirea.photostudio;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import ru.mirea.photostudio.config.JwtConfig;
import ru.mirea.photostudio.config.JwtProperties;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Проверка JwtDecoder без Spring-контекста и БД: действительный токен, истёкший, без exp, чужой издатель.
 * Токены подписываются тем же JwtEncoder, что и в приложении, поэтому подпись корректна, а отклонение вызвано
 * именно проверкой поля.
 */
class JwtValidationTest {
    private JwtEncoder encoder;
    private JwtDecoder decoder;

    @BeforeEach
    void setUp() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        JwtProperties properties = new JwtProperties();
        properties.setSecret(Base64.getEncoder().encodeToString(bytes));
        properties.setIssuer("photostudio");
        JwtConfig config = new JwtConfig();
        var key = config.jwtKey(properties);
        encoder = config.jwtEncoder(key);
        decoder = config.jwtDecoder(key, properties);
    }

    @Test
    void acceptsValidToken() {
        String token = token("photostudio", "1", Instant.now().plusSeconds(60));
        assertEquals("1", decoder.decode(token).getSubject());
    }

    @Test
    void rejectsExpiredToken() {
        String token = token("photostudio", "1", Instant.now().minusSeconds(10));
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void rejectsTokenWithoutExpiration() {
        String token = token("photostudio", "1", null);
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void rejectsForeignIssuer() {
        String token = token("someone-else", "1", Instant.now().plusSeconds(60));
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    @Test
    void rejectsNonNumericSubject() {
        String token = token("photostudio", "admin", Instant.now().plusSeconds(60));
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    private String token(String issuer, String subject, Instant expiration) {
        var claims = JwtClaimsSet.builder()
                .issuer(issuer).subject(subject)
                .issuedAt(Instant.now().minusSeconds(60));
        if (expiration != null) {
            claims.expiresAt(expiration);
        }
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }
}
