package ru.mirea.photostudio.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Настройки JWT из application.properties (app.jwt.*). Секрет берётся из переменной окружения JWT_SECRET. */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {
    @NotBlank
    private String secret;

    @NotBlank
    private String issuer;

    @Min(1)
    private long ttlSeconds = 900;

    @Min(0)
    private long clockSkewSeconds = 0;
}
