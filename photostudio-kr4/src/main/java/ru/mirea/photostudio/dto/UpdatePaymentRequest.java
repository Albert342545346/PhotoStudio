package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.PaymentMethod;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** Бронирование и дата платежа не меняются. */
@Getter
@Setter
public class UpdatePaymentRequest {
    @NotNull(message = "Укажите сумму")
    @Positive(message = "Сумма должна быть больше нуля")
    @Digits(integer = 10, fraction = 2, message = "Сумма: до 10 цифр до запятой и 2 после")
    private BigDecimal amount;

    @NotNull(message = "Укажите способ оплаты")
    private PaymentMethod method;
}
