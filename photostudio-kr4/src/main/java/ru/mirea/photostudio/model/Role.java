package ru.mirea.photostudio.model;

/**
 * Роли пользователей API (КР 4).
 * <ul>
 *   <li>ADMIN — полный доступ ко всем ресурсам;</li>
 *   <li>USER — клиент студии: свои бронирования и платежи, создаёт брони на себя, может отменить свою бронь;</li>
 *   <li>PHOTOGRAPHER — фотограф: видит только свои бронирования, подтверждает и завершает их.</li>
 * </ul>
 */
public enum Role {
    USER, ADMIN, PHOTOGRAPHER;

    /** Какой новый статус бронирования эта роль вправе установить (владение бронью проверяется отдельно). */
    public boolean canSetStatus(BookingStatus status) {
        return switch (this) {
            case ADMIN -> true;
            case USER -> status == BookingStatus.CANCELLED;
            case PHOTOGRAPHER -> status == BookingStatus.CONFIRMED || status == BookingStatus.COMPLETED;
        };
    }
}
