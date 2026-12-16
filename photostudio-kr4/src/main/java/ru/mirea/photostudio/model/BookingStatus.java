package ru.mirea.photostudio.model;

import java.util.List;

/** Статус бронирования и разрешённые переходы между статусами. */
public enum BookingStatus {
    CREATED,
    CONFIRMED,
    COMPLETED,
    CANCELLED;

    /** Статусы, при которых бронирование занимает время фотографа и зала. */
    public static final List<BookingStatus> ACTIVE = List.of(CREATED, CONFIRMED);

    /** Из конечного статуса выйти нельзя. */
    public boolean isFinal() {
        return this == COMPLETED || this == CANCELLED;
    }

    /**
     * CREATED   -> CONFIRMED | CANCELLED
     * CONFIRMED -> COMPLETED | CANCELLED
     * COMPLETED, CANCELLED -> (переходов нет)
     */
    public boolean canTransitionTo(BookingStatus next) {
        return switch (this) {
            case CREATED -> next == CONFIRMED || next == CANCELLED;
            case CONFIRMED -> next == COMPLETED || next == CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
