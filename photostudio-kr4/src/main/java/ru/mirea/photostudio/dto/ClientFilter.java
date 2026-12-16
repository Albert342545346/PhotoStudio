package ru.mirea.photostudio.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/** Необязательные условия поиска клиентов (применяются совместно). */
@Getter
@Builder
public class ClientFilter {
    private final Long id;
    private final String fullName;     // часть строки, без учёта регистра
    private final String phone;        // часть строки
    private final String email;        // часть строки, без учёта регистра
    private final Boolean vip;
    private final LocalDateTime registeredFrom;
    private final LocalDateTime registeredTo;
}
