package ru.mirea.photostudio.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.util.Base64;

/** Ключ HS256, подпись новых токенов (JwtEncoder) и проверка полученных (JwtDecoder: подпись, exp, iss, sub). */
@Configuration
@EnableConfigurationProperties(JwtProperties.class)
public class JwtConfig {

    @Bean
    public SecretKey jwtKey(JwtProperties properties) {
        byte[] bytes = Base64.getDecoder().decode(properties.getSecret());
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET: нужно минимум 32 случайных байта");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtKey) {
        return NimbusJwtEncoder.withSecretKey(jwtKey)
                .algorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtKey, JwtProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtKey)
                .macAlgorithm(MacAlgorithm.HS256).build();
        JwtTimestampValidator timestamps = new JwtTimestampValidator(
                Duration.ofSeconds(properties.getClockSkewSeconds()));
        // exp обязателен: токен без срока действия сервер не принимает
        timestamps.setAllowEmptyExpiryClaim(false);
        JwtClaimValidator<String> subject = new JwtClaimValidator<>("sub", value -> {
            try {
                return Long.parseLong(value) > 0;
            } catch (NumberFormatException ex) {
                return false;
            }
        });
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestamps, new JwtIssuerValidator(properties.getIssuer()), subject));
        return decoder;
    }
}
