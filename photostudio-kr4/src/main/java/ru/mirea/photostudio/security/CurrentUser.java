package ru.mirea.photostudio.security;

import org.springframework.security.access.AccessDeniedException;
import ru.mirea.photostudio.model.Booking;
import ru.mirea.photostudio.model.Role;

/**
 * Текущий пользователь запроса: роль берётся из проверенного JWT, связи с клиентом/фотографом — из БД.
 * Сервисы используют его для «своих» данных и проверки владельца.
 */
public record CurrentUser(Long id, String username, Role role, Long clientId, Long photographerId) {

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    /** Для USER — ID его клиента (иначе 403), для остальных ролей null (без ограничения по клиенту). */
    public Long clientScope() {
        if (role != Role.USER) {
            return null;
        }
        if (clientId == null) {
            throw new AccessDeniedException("У учётной записи нет профиля клиента");
        }
        return clientId;
    }

    /** Для PHOTOGRAPHER — ID его фотографа (иначе 403), для остальных ролей null. */
    public Long photographerScope() {
        if (role != Role.PHOTOGRAPHER) {
            return null;
        }
        if (photographerId == null) {
            throw new AccessDeniedException("У учётной записи нет профиля фотографа");
        }
        return photographerId;
    }

    /** Бронирование «своё»: админу доступны все, клиенту — его, фотографу — те, где он назначен. */
    public boolean canAccess(Booking booking) {
        return switch (role) {
            case ADMIN -> true;
            case USER -> clientId != null && clientId.equals(booking.getClient().getId());
            case PHOTOGRAPHER -> photographerId != null && photographerId.equals(booking.getPhotographer().getId());
        };
    }
}
