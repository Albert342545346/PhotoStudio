package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.SessionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Статус (CREATED) и стоимость назначает сервис, id — база данных.
 * clientId указывает только ADMIN (бронь от имени клиента); для USER клиент берётся из JWT, а переданное значение игнорируется.
 */
@Getter
@Setter
public class CreateBookingRequest {
    @Positive(message = "ID клиента должен быть больше нуля")
    private Long clientId;

    @NotNull(message = "Укажите ID фотографа")
    @Positive(message = "ID фотографа должен быть больше нуля")
    private Long photographerId;

    @NotNull(message = "Укажите ID зала")
    @Positive(message = "ID зала должен быть больше нуля")
    private Long hallId;

    @NotNull(message = "Укажите тип съёмки")
    private SessionType sessionType;

    @NotNull(message = "Укажите время начала")
    private LocalDateTime startTime;

    @NotNull(message = "Укажите время окончания")
    private LocalDateTime endTime;

    @NotNull(message = "Укажите количество участников")
    @Positive(message = "Участников должно быть не меньше 1")
    private Integer participants;

    @Size(max = 255, message = "Комментарий не должен быть длиннее 255 символов")
    private String comment;
}
