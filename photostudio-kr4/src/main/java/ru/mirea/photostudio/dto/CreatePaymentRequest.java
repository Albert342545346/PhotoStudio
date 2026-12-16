package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.PaymentMethod;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/** Дату платежа назначает сервис. */
@Getter
@Setter
public class CreatePaymentRequest {
    @NotNull(message = "Укажите ID бронирования")
    @Positive(message = "ID бронирования должен быть больше нуля")
    private Long bookingId;

    @NotNull(message = "Укажите сумму")
    @Positive(message = "Сумма должна быть больше нуля")
    @Digits(integer = 10, fraction = 2, message = "Сумма: до 10 цифр до запятой и 2 после")
    private BigDecimal amount;

    @NotNull(message = "Укажите способ оплаты")
    private PaymentMethod method;
}
