package ru.mirea.photostudio.controller;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.mirea.photostudio.dto.CreateHallRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.HallFilter;
import ru.mirea.photostudio.dto.HallResponse;
import ru.mirea.photostudio.dto.UpdateHallRequest;
import ru.mirea.photostudio.service.HallService;

import java.math.BigDecimal;
import java.util.List;

/**
 * CRUD для /halls. Список: необязательные фильтры (применяются совместно) + sort/direction.
 */
@RestController
@RequestMapping("/halls")
@RequiredArgsConstructor
public class HallController {
    private final HallService hallService;

    @GetMapping
    public List<HallResponse> getAll(
            @RequestParam(name = "id", required = false) @Positive(message = "ID должен быть больше нуля") Long id,
            @RequestParam(name = "name", required = false) @Size(max = 100, message = "Не длиннее 100 символов") String name,
            @RequestParam(name = "capacityMin", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") Integer capacityMin,
            @RequestParam(name = "capacityMax", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") Integer capacityMax,
            @RequestParam(name = "hourlyPriceMin", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") BigDecimal hourlyPriceMin,
            @RequestParam(name = "hourlyPriceMax", required = false) @PositiveOrZero(message = "Значение не может быть отрицательным") BigDecimal hourlyPriceMax,
            @RequestParam(name = "description", required = false) @Size(max = 255, message = "Не длиннее 255 символов") String description,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "direction", required = false) String direction) {
        HallFilter filter = HallFilter.builder()
                .id(id)
                .name(name)
                .capacityMin(capacityMin)
                .capacityMax(capacityMax)
                .hourlyPriceMin(hourlyPriceMin)
                .hourlyPriceMax(hourlyPriceMax)
                .description(description)
                .build();
        return hallService.getAll(filter, sort, direction);
    }

    @GetMapping("/{id}")
    public HallResponse getById(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id) {
        return hallService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HallResponse create(@Valid @RequestBody CreateHallRequest request) {
        return hallService.create(request);
    }

    @PutMapping("/{id}")
    public HallResponse update(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id,
            @Valid @RequestBody UpdateHallRequest request) {
        return hallService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public DeleteResponse delete(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id) {
        return hallService.delete(id);
    }
}
