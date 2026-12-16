package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.BookingStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ChangeBookingStatusRequest {
    @NotNull(message = "Укажите статус бронирования")
    private BookingStatus status;
}
