package ru.mirea.photostudio.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class TokenResponse {
    private final String accessToken;
    private final String tokenType;
    private final long expiresIn;
    private final Instant expiresAt;
}
