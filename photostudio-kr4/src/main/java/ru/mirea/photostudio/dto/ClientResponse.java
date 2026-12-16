package ru.mirea.photostudio.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class ClientResponse {
    private final Long id;
    private final String fullName;
    private final String phone;
    private final String email;
    private final boolean vip;
    private final LocalDateTime registeredAt;
}
