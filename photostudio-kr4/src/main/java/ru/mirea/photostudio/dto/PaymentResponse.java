package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class PaymentResponse {
    private final Long id;
    private final Long bookingId;
    private final BigDecimal amount;
    private final PaymentMethod method;
    private final LocalDateTime paidAt;
}
