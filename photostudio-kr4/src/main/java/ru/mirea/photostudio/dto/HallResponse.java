package ru.mirea.photostudio.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class HallResponse {
    private final Long id;
    private final String name;
    private final int capacity;
    private final BigDecimal hourlyPrice;
    private final String description;
}
