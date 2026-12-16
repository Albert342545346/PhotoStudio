package ru.mirea.photostudio.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class HallFilter {
    private final Long id;
    private final String name;
    private final Integer capacityMin;
    private final Integer capacityMax;
    private final BigDecimal hourlyPriceMin;
    private final BigDecimal hourlyPriceMax;
    private final String description;
}
