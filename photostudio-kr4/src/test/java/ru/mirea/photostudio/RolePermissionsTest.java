package ru.mirea.photostudio;

import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import ru.mirea.photostudio.model.Booking;
import ru.mirea.photostudio.model.BookingStatus;
import ru.mirea.photostudio.model.Client;
import ru.mirea.photostudio.model.Photographer;
import ru.mirea.photostudio.model.Role;
import ru.mirea.photostudio.security.CurrentUser;

import static org.junit.jupiter.api.Assertions.*;

/** Права ролей без Spring-контекста и БД: допустимые статусы и владение бронированием. */
class RolePermissionsTest {

    @Test
    void adminCanSetAnyStatus() {
        for (BookingStatus status : BookingStatus.values()) {
            assertTrue(Role.ADMIN.canSetStatus(status));
        }
    }

    @Test
    void userCanOnlyCancel() {
        assertTrue(Role.USER.canSetStatus(BookingStatus.CANCELLED));
        assertFalse(Role.USER.canSetStatus(BookingStatus.CONFIRMED));
        assertFalse(Role.USER.canSetStatus(BookingStatus.COMPLETED));
    }

    @Test
    void photographerCanConfirmAndCompleteButNotCancel() {
        assertTrue(Role.PHOTOGRAPHER.canSetStatus(BookingStatus.CONFIRMED));
        assertTrue(Role.PHOTOGRAPHER.canSetStatus(BookingStatus.COMPLETED));
        assertFalse(Role.PHOTOGRAPHER.canSetStatus(BookingStatus.CANCELLED));
    }

    @Test
    void ownershipOfBooking() {
        Booking booking = booking(10L, 20L);
        CurrentUser admin = new CurrentUser(1L, "admin", Role.ADMIN, null, null);
        CurrentUser owner = new CurrentUser(2L, "owner", Role.USER, 10L, null);
        CurrentUser stranger = new CurrentUser(3L, "stranger", Role.USER, 11L, null);
        CurrentUser assigned = new CurrentUser(4L, "ph", Role.PHOTOGRAPHER, null, 20L);
        CurrentUser otherPhotographer = new CurrentUser(5L, "ph2", Role.PHOTOGRAPHER, null, 21L);

        assertTrue(admin.canAccess(booking));
        assertTrue(owner.canAccess(booking));
        assertFalse(stranger.canAccess(booking));
        assertTrue(assigned.canAccess(booking));
        assertFalse(otherPhotographer.canAccess(booking));
    }

    @Test
    void scopesAreSetOnlyForOwnRole() {
        CurrentUser user = new CurrentUser(2L, "u", Role.USER, 10L, null);
        CurrentUser photographer = new CurrentUser(4L, "p", Role.PHOTOGRAPHER, null, 20L);
        CurrentUser admin = new CurrentUser(1L, "a", Role.ADMIN, null, null);

        assertEquals(10L, user.clientScope());
        assertNull(user.photographerScope());
        assertEquals(20L, photographer.photographerScope());
        assertNull(photographer.clientScope());
        assertNull(admin.clientScope());
        assertNull(admin.photographerScope());
    }

    @Test
    void userWithoutClientProfileIsDenied() {
        CurrentUser broken = new CurrentUser(9L, "broken", Role.USER, null, null);
        assertThrows(AccessDeniedException.class, broken::clientScope);
    }

    private Booking booking(Long clientId, Long photographerId) {
        Client client = new Client();
        client.setId(clientId);
        Photographer photographer = new Photographer();
        photographer.setId(photographerId);
        Booking booking = new Booking();
        booking.setClient(client);
        booking.setPhotographer(photographer);
        return booking;
    }
}
