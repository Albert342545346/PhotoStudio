package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.BookingStatus;
import ru.mirea.photostudio.model.SessionType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class BookingFilter {
    private final Long id;
    private final Long clientId;
    private final Long photographerId;
    private final Long hallId;
    private final SessionType sessionType;
    private final BookingStatus status;
    private final LocalDateTime startFrom;
    private final LocalDateTime startTo;
    private final LocalDateTime endFrom;
    private final LocalDateTime endTo;
    private final Integer participantsMin;
    private final Integer participantsMax;
    private final BigDecimal priceMin;
    private final BigDecimal priceMax;
    private final String comment;
    private final LocalDateTime createdFrom;
    private final LocalDateTime createdTo;
}
