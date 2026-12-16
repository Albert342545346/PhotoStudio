package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.SessionType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** Клиент и статус не меняются: статус меняется отдельной операцией PATCH /bookings/{id}/status. */
@Getter
@Setter
public class UpdateBookingRequest {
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
