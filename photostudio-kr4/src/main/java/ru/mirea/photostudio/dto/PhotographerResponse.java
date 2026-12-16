package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.SessionType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class PhotographerResponse {
    private final Long id;
    private final String fullName;
    private final String phone;
    private final String email;
    private final SessionType specialization;
    private final BigDecimal hourlyRate;
    private final boolean active;
}
