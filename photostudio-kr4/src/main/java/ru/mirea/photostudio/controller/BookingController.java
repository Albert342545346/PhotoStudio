package ru.mirea.photostudio.controller;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import ru.mirea.photostudio.dto.BookingFilter;
import ru.mirea.photostudio.dto.BookingResponse;
import ru.mirea.photostudio.dto.ChangeBookingStatusRequest;
import ru.mirea.photostudio.dto.CreateBookingRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.UpdateBookingRequest;
import ru.mirea.photostudio.model.BookingStatus;
import ru.mirea.photostudio.model.SessionType;
import ru.mirea.photostudio.service.BookingService;
import ru.mirea.photostudio.service.CurrentUserService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * CRUD для /bookings. Список: необязательные фильтры (применяются совместно) + sort/direction.
 * Доступ по ролям (КР 4): ADMIN — всё; USER — свои брони; PHOTOGRAPHER — брони, где он назначен.
 * Текущего пользователя контроллер получает из проверенного JWT (@AuthenticationPrincipal Jwt).
 */
@RestController
@RequestMapping("/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookingService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public List<BookingResponse> getAll(
            @RequestParam(name = "id", required = false) @Positive(message = "ID должен быть больше нуля") Long id,
            @RequestParam(name = "clientId", required = false) @Positive(message = "ID клиента должен быть больше нуля") Long clientId,
            @RequestParam(name = "photographerId", required = false) @Positive(message = "ID фотографа должен быть больше нуля") Long photographerId,
            @RequestParam(name = "hallId", required = false) @Positive(message = "ID зала должен быть больше нуля") Long hallId,
            @RequestParam(name = "sessionType", required = false) SessionType sessionType,
            @RequestParam(name = "status", required = false) BookingStatus status,
            @RequestParam(name = "startFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startFrom,
            @RequestParam(name = "startTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTo,
            @RequestParam(name = "endFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endFrom,
            @RequestParam(name = "endTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endTo,
            @RequestParam(name = "participantsMin", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") Integer participantsMin,
            @RequestParam(name = "participantsMax", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") Integer participantsMax,
            @RequestParam(name = "priceMin", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") BigDecimal priceMin,
            @RequestParam(name = "priceMax", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") BigDecimal priceMax,
            @RequestParam(name = "comment", required = false) @Size(max = 255, message = "Не длиннее 255 символов") String comment,
            @RequestParam(name = "createdFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdFrom,
            @RequestParam(name = "createdTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime createdTo,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "direction", required = false) String direction,
            @AuthenticationPrincipal Jwt jwt) {
        BookingFilter filter = BookingFilter.builder()
                .id(id)
                .clientId(clientId)
                .photographerId(photographerId)
                .hallId(hallId)
                .sessionType(sessionType)
                .status(status)
                .startFrom(startFrom)
                .startTo(startTo)
                .endFrom(endFrom)
                .endTo(endTo)
                .participantsMin(participantsMin)
                .participantsMax(participantsMax)
                .priceMin(priceMin)
                .priceMax(priceMax)
                .comment(comment)
                .createdFrom(createdFrom)
                .createdTo(createdTo)
                .build();
        return bookingService.getAll(filter, sort, direction, currentUserService.resolve(jwt));
    }

    @GetMapping("/{id}")
    public BookingResponse getById(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id,
            @AuthenticationPrincipal Jwt jwt) {
        return bookingService.getById(id, currentUserService.resolve(jwt));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody CreateBookingRequest request,
                                  @AuthenticationPrincipal Jwt jwt) {
        return bookingService.create(request, currentUserService.resolve(jwt));
    }

    @PutMapping("/{id}")
    public BookingResponse update(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id,
            @Valid @RequestBody UpdateBookingRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return bookingService.update(id, request, currentUserService.resolve(jwt));
    }

    /** Смена статуса: допустимые переходы проверяет сервис (409 при нарушении). */
    @PatchMapping("/{id}/status")
    public BookingResponse changeStatus(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id,
            @Valid @RequestBody ChangeBookingStatusRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return bookingService.changeStatus(id, request.getStatus(), currentUserService.resolve(jwt));
    }

    @DeleteMapping("/{id}")
    public DeleteResponse delete(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id) {
        return bookingService.delete(id);
    }
}
