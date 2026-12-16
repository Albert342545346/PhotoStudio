package ru.mirea.photostudio.model;

import java.math.BigDecimal;

/** Тип фотосъёмки. Коэффициент влияет на итоговую стоимость. */
public enum SessionType {
    PORTRAIT("1.00"),
    FAMILY("1.10"),
    LOVE_STORY("1.10"),
    PRODUCT("1.20"),
    CORPORATE("1.30"),
    WEDDING("1.50");

    private final BigDecimal coefficient;

    SessionType(String coefficient) {
        this.coefficient = new BigDecimal(coefficient);
    }

    public BigDecimal getCoefficient() {
        return coefficient;
    }
}
