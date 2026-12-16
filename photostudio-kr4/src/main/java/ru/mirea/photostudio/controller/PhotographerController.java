package ru.mirea.photostudio.controller;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.mirea.photostudio.dto.CreatePhotographerRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.PhotographerFilter;
import ru.mirea.photostudio.dto.PhotographerResponse;
import ru.mirea.photostudio.dto.UpdatePhotographerRequest;
import ru.mirea.photostudio.model.SessionType;
import ru.mirea.photostudio.service.PhotographerService;

import java.math.BigDecimal;
import java.util.List;

/**
 * CRUD для /photographers. Список: необязательные фильтры (применяются совместно) + sort/direction.
 */
@RestController
@RequestMapping("/photographers")
@RequiredArgsConstructor
public class PhotographerController {
    private final PhotographerService photographerService;

    @GetMapping
    public List<PhotographerResponse> getAll(
            @RequestParam(name = "id", required = false) @Positive(message = "ID должен быть больше нуля") Long id,
            @RequestParam(name = "fullName", required = false) @Size(max = 100, message = "Не длиннее 100 символов") String fullName,
            @RequestParam(name = "phone", required = false) @Size(max = 20, message = "Не длиннее 20 символов") String phone,
            @RequestParam(name = "email", required = false) @Size(max = 100, message = "Не длиннее 100 символов") String email,
            @RequestParam(name = "specialization", required = false) SessionType specialization,
            @RequestParam(name = "hourlyRateMin", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") BigDecimal hourlyRateMin,
            @RequestParam(name = "hourlyRateMax", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") BigDecimal hourlyRateMax,
            @RequestParam(name = "active", required = false) Boolean active,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "direction", required = false) String direction) {
        PhotographerFilter filter = PhotographerFilter.builder()
                .id(id)
                .fullName(fullName)
                .phone(phone)
                .email(email)
                .specialization(specialization)
                .hourlyRateMin(hourlyRateMin)
                .hourlyRateMax(hourlyRateMax)
                .active(active)
                .build();
        return photographerService.getAll(filter, sort, direction);
    }

    @GetMapping("/{id}")
    public PhotographerResponse getById(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id) {
        return photographerService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PhotographerResponse create(@Valid @RequestBody CreatePhotographerRequest request) {
        return photographerService.create(request);
    }

    @PutMapping("/{id}")
    public PhotographerResponse update(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id,
            @Valid @RequestBody UpdatePhotographerRequest request) {
        return photographerService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public DeleteResponse delete(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id) {
        return photographerService.delete(id);
    }
}
