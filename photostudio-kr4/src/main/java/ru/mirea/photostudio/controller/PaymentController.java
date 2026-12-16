package ru.mirea.photostudio.controller;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ru.mirea.photostudio.dto.CreatePaymentRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.PaymentFilter;
import ru.mirea.photostudio.dto.PaymentResponse;
import ru.mirea.photostudio.dto.UpdatePaymentRequest;
import ru.mirea.photostudio.model.PaymentMethod;
import ru.mirea.photostudio.service.CurrentUserService;
import ru.mirea.photostudio.service.PaymentService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * CRUD для /payments. Список: необязательные фильтры (применяются совместно) + sort/direction.
 * Чтение: ADMIN — все платежи, USER/PHOTOGRAPHER — только по своим бронированиям. Запись — только ADMIN.
 */
@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService paymentService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public List<PaymentResponse> getAll(
            @RequestParam(name = "id", required = false) @Positive(message = "ID должен быть больше нуля") Long id,
            @RequestParam(name = "bookingId", required = false) @Positive(message = "ID бронирования должен быть больше нуля") Long bookingId,
            @RequestParam(name = "amountMin", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") BigDecimal amountMin,
            @RequestParam(name = "amountMax", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") BigDecimal amountMax,
            @RequestParam(name = "method", required = false) PaymentMethod method,
            @RequestParam(name = "paidFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime paidFrom,
            @RequestParam(name = "paidTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime paidTo,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "direction", required = false) String direction,
            @AuthenticationPrincipal Jwt jwt) {
        PaymentFilter filter = PaymentFilter.builder()
                .id(id)
                .bookingId(bookingId)
                .amountMin(amountMin)
                .amountMax(amountMax)
                .method(method)
                .paidFrom(paidFrom)
                .paidTo(paidTo)
                .build();
        return paymentService.getAll(filter, sort, direction, currentUserService.resolve(jwt));
    }

    @GetMapping("/{id}")
    public PaymentResponse getById(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id,
            @AuthenticationPrincipal Jwt jwt) {
        return paymentService.getById(id, currentUserService.resolve(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse create(@Valid @RequestBody CreatePaymentRequest request) {
        return paymentService.create(request);
    }

    @PutMapping("/{id}")
    public PaymentResponse update(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id,
            @Valid @RequestBody UpdatePaymentRequest request) {
        return paymentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public DeleteResponse delete(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id) {
        return paymentService.delete(id);
    }
}
