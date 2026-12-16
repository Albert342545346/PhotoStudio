package ru.mirea.photostudio.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookingStatusTest {
    @Test
    void allowedTransitions() {
        assertTrue(BookingStatus.CREATED.canTransitionTo(BookingStatus.CONFIRMED));
        assertTrue(BookingStatus.CREATED.canTransitionTo(BookingStatus.CANCELLED));
        assertTrue(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.COMPLETED));
        assertTrue(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.CANCELLED));
    }

    @Test
    void forbiddenTransitions() {
        assertFalse(BookingStatus.CREATED.canTransitionTo(BookingStatus.COMPLETED));
        assertFalse(BookingStatus.COMPLETED.canTransitionTo(BookingStatus.CREATED));
        assertFalse(BookingStatus.CANCELLED.canTransitionTo(BookingStatus.CONFIRMED));
        assertTrue(BookingStatus.COMPLETED.isFinal());
    }
}
