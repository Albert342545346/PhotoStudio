package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.BookingStatus;
import ru.mirea.photostudio.model.SessionType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class BookingResponse {
    private final Long id;
    private final Long clientId;
    private final String clientName;
    private final Long photographerId;
    private final String photographerName;
    private final Long hallId;
    private final String hallName;
    private final SessionType sessionType;
    private final BookingStatus status;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;
    private final int participants;
    private final BigDecimal totalPrice;
    private final String comment;
    private final LocalDateTime createdAt;
}
