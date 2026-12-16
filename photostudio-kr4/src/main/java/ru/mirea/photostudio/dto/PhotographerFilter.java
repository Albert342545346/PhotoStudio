package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.SessionType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class PhotographerFilter {
    private final Long id;
    private final String fullName;
    private final String phone;
    private final String email;
    private final SessionType specialization;
    private final BigDecimal hourlyRateMin;
    private final BigDecimal hourlyRateMax;
    private final Boolean active;
}
