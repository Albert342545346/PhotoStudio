package ru.mirea.photostudio.service;

import ru.mirea.photostudio.model.SessionType;
import ru.mirea.photostudio.service.pricing.PricingContext;
import ru.mirea.photostudio.service.pricing.PricingStrategy;
import ru.mirea.photostudio.service.pricing.StandardPricing;
import ru.mirea.photostudio.service.pricing.VipDiscountPricing;
import ru.mirea.photostudio.service.pricing.WeekendPricing;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Проверка расчёта цены на данных из sql/data.sql (чистый JUnit, без БД). */
class PricingTest {
    private final PricingStrategy pricing = new VipDiscountPricing(new WeekendPricing(new StandardPricing()));

    private void assertPrice(String expected, PricingContext context) {
        assertEquals(0, new BigDecimal(expected).compareTo(pricing.calculate(context)));
    }

    @Test
    void portraitOnSaturdayForRegularClient() {
        // бронирование №1: 2 ч × (2000 + 1200) × 1.00 × 1.20 (суббота)
        assertPrice("7680.00", new PricingContext(SessionType.PORTRAIT, new BigDecimal("2.00"),
                new BigDecimal("2000"), new BigDecimal("1200"), LocalDateTime.of(2026, 9, 5, 11, 0), false));
    }

    @Test
    void weddingOnSaturdayForVipClient() {
        // бронирование №2: 6 ч × (2500 + 2000) × 1.50 × 1.20 × 0.90
        assertPrice("43740.00", new PricingContext(SessionType.WEDDING, new BigDecimal("6.00"),
                new BigDecimal("2500"), new BigDecimal("2000"), LocalDateTime.of(2026, 9, 12, 10, 0), true));
    }

    @Test
    void portraitOnWeekdayForRegularClient() {
        // бронирование №5: 1,5 ч × (2000 + 1500), будний день, без наценки и скидки
        assertPrice("5250.00", new PricingContext(SessionType.PORTRAIT, new BigDecimal("1.50"),
                new BigDecimal("2000"), new BigDecimal("1500"), LocalDateTime.of(2026, 10, 8, 15, 0), false));
    }
}
