package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.PaymentMethod;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class PaymentFilter {
    private final Long id;
    private final Long bookingId;
    private final BigDecimal amountMin;
    private final BigDecimal amountMax;
    private final PaymentMethod method;
    private final LocalDateTime paidFrom;
    private final LocalDateTime paidTo;
}
