package ru.mirea.photostudio.service;

import ru.mirea.photostudio.dto.BookingFilter;
import ru.mirea.photostudio.dto.BookingResponse;
import ru.mirea.photostudio.dto.CreateBookingRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.UpdateBookingRequest;
import ru.mirea.photostudio.exception.BusinessRuleException;
import ru.mirea.photostudio.exception.InvalidQueryException;
import ru.mirea.photostudio.exception.ResourceNotFoundException;
import ru.mirea.photostudio.model.Booking;
import ru.mirea.photostudio.model.BookingStatus;
import ru.mirea.photostudio.model.Client;
import ru.mirea.photostudio.model.Hall;
import ru.mirea.photostudio.model.Photographer;
import ru.mirea.photostudio.model.Role;
import ru.mirea.photostudio.model.SessionType;
import ru.mirea.photostudio.repository.BookingRepository;
import ru.mirea.photostudio.repository.ClientRepository;
import ru.mirea.photostudio.repository.HallRepository;
import ru.mirea.photostudio.repository.PaymentRepository;
import ru.mirea.photostudio.repository.PhotographerRepository;
import ru.mirea.photostudio.security.CurrentUser;
import ru.mirea.photostudio.service.pricing.PricingContext;
import ru.mirea.photostudio.service.pricing.PricingStrategy;
import ru.mirea.photostudio.service.pricing.StandardPricing;
import ru.mirea.photostudio.service.pricing.VipDiscountPricing;
import ru.mirea.photostudio.service.pricing.WeekendPricing;
import ru.mirea.photostudio.util.QuerySupport;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Бизнес-логика бронирований. Правила (нарушение -> 409 Conflict):
 * <ol>
 *   <li>клиент, фотограф и зал должны существовать (иначе 404);</li>
 *   <li>фотограф должен работать (active);</li>
 *   <li>окончание позже начала; съёмка укладывается в одни сутки;</li>
 *   <li>новое время начала не может быть в прошлом;</li>
 *   <li>студия работает с 09:00 до 21:00;</li>
 *   <li>длительность от 1 до 8 часов, кратна 30 минутам;</li>
 *   <li>число участников не больше вместимости зала;</li>
 *   <li>фотограф и зал не могут иметь два пересекающихся активных бронирования;</li>
 *   <li>переходы статусов: CREATED→CONFIRMED|CANCELLED, CONFIRMED→COMPLETED|CANCELLED;</li>
 *   <li>подтвердить можно только будущее бронирование, завершить — только начавшееся;</li>
 *   <li>завершённое и отменённое бронирование нельзя изменять;</li>
 *   <li>нельзя удалить подтверждённое/завершённое бронирование и бронирование с платежами.</li>
 * </ol>
 * Стоимость считается на сервере (клиент её не передаёт): VIP −10%, выходные +20%, коэффициент типа съёмки.
 * <p>
 * Права по ролям (КР 4; нарушение -> 403):
 * <ul>
 *   <li>ADMIN — всё; USER — видит и меняет только свои брони, создаёт бронь на себя (клиент берётся из JWT),
 *       из статусов может только отменить; PHOTOGRAPHER — видит только свои брони, может подтвердить и завершить;</li>
 *   <li>удаление бронирования — только ADMIN.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class BookingService {
    public static final LocalTime OPEN_TIME = LocalTime.of(9, 0);
    public static final LocalTime CLOSE_TIME = LocalTime.of(21, 0);
    private static final long MIN_MINUTES = 60;
    private static final long MAX_MINUTES = 8 * 60;
    private static final long STEP_MINUTES = 30;

    private static final Map<String, String> SORT_FIELDS = QuerySupport.fields(
            "id", "id",
            "clientId", "client.id",
            "photographerId", "photographer.id",
            "hallId", "hall.id",
            "sessionType", "sessionType",
            "status", "status",
            "startTime", "startTime",
            "endTime", "endTime",
            "participants", "participants",
            "totalPrice", "totalPrice",
            "comment", "comment",
            "createdAt", "createdAt");

    private final PricingStrategy pricing = new VipDiscountPricing(new WeekendPricing(new StandardPricing()));

    private final BookingRepository bookingRepository;
    private final ClientRepository clientRepository;
    private final PhotographerRepository photographerRepository;
    private final HallRepository hallRepository;
    private final PaymentRepository paymentRepository;

    // ---------- чтение ----------

    @Transactional(readOnly = true)
    public List<BookingResponse> getAll(BookingFilter f, String sort, String direction, CurrentUser user) {
        QuerySupport.checkRange(f.getStartFrom(), f.getStartTo(), "startFrom/startTo");
        QuerySupport.checkRange(f.getEndFrom(), f.getEndTo(), "endFrom/endTo");
        QuerySupport.checkRange(f.getCreatedFrom(), f.getCreatedTo(), "createdFrom/createdTo");
        QuerySupport.checkRange(f.getParticipantsMin(), f.getParticipantsMax(), "participantsMin/participantsMax");
        QuerySupport.checkRange(f.getPriceMin(), f.getPriceMax(), "priceMin/priceMax");
        Sort order = QuerySupport.sort(sort, direction, SORT_FIELDS);
        // «свои» данные: USER видит только брони своего клиента, PHOTOGRAPHER — только свои съёмки
        Long ownClientId = user.clientScope();
        Long ownPhotographerId = user.photographerScope();
        Specification<Booking> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (ownClientId != null) {
                p.add(cb.equal(root.get("client").get("id"), ownClientId));
            }
            if (ownPhotographerId != null) {
                p.add(cb.equal(root.get("photographer").get("id"), ownPhotographerId));
            }
            if (f.getId() != null) {
                p.add(cb.equal(root.get("id"), f.getId()));
            }
            if (f.getClientId() != null) {
                p.add(cb.equal(root.get("client").get("id"), f.getClientId()));
            }
            if (f.getPhotographerId() != null) {
                p.add(cb.equal(root.get("photographer").get("id"), f.getPhotographerId()));
            }
            if (f.getHallId() != null) {
                p.add(cb.equal(root.get("hall").get("id"), f.getHallId()));
            }
            if (f.getSessionType() != null) {
                p.add(cb.equal(root.get("sessionType"), f.getSessionType()));
            }
            if (f.getStatus() != null) {
                p.add(cb.equal(root.get("status"), f.getStatus()));
            }
            if (f.getStartFrom() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("startTime"), f.getStartFrom()));
            }
            if (f.getStartTo() != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalDateTime>get("startTime"), f.getStartTo()));
            }
            if (f.getEndFrom() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("endTime"), f.getEndFrom()));
            }
            if (f.getEndTo() != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalDateTime>get("endTime"), f.getEndTo()));
            }
            if (f.getParticipantsMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<Integer>get("participants"), f.getParticipantsMin()));
            }
            if (f.getParticipantsMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<Integer>get("participants"), f.getParticipantsMax()));
            }
            if (f.getPriceMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("totalPrice"), f.getPriceMin()));
            }
            if (f.getPriceMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("totalPrice"), f.getPriceMax()));
            }
            if (QuerySupport.has(f.getComment())) {
                p.add(QuerySupport.contains(cb, root.<String>get("comment"), f.getComment()));
            }
            if (f.getCreatedFrom() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("createdAt"), f.getCreatedFrom()));
            }
            if (f.getCreatedTo() != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalDateTime>get("createdAt"), f.getCreatedTo()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return bookingRepository.findAll(spec, order).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getById(Long id, CurrentUser user) {
        Booking booking = find(id);
        checkAccess(booking, user);
        return toResponse(booking);
    }

    // ---------- создание, изменение, удаление ----------

    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    @Transactional
    public BookingResponse create(CreateBookingRequest request, CurrentUser user) {
        Long clientId = resolveClientId(request, user);
        Booking booking = new Booking();
        booking.setClient(clientRepository.findById(clientId)
                .orElseThrow(() -> new ResourceNotFoundException("Клиент", clientId)));
        booking.setPhotographer(findPhotographer(request.getPhotographerId()));
        booking.setHall(findHall(request.getHallId()));
        booking.setSessionType(request.getSessionType());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setParticipants(request.getParticipants());
        booking.setComment(normalizeComment(request.getComment()));
        validateAndPrice(booking, true, 0L);
        booking.setStatus(BookingStatus.CREATED);
        booking.setCreatedAt(LocalDateTime.now());
        return toResponse(bookingRepository.save(booking));
    }

    /** Изменение параметров брони. Клиент и статус не меняются (статус — через changeStatus). */
    @PreAuthorize("hasAnyRole('ADMIN', 'USER')")
    @Transactional
    public BookingResponse update(Long id, UpdateBookingRequest request, CurrentUser user) {
        Booking booking = find(id);
        checkAccess(booking, user);
        if (booking.getStatus().isFinal()) {
            throw new BusinessRuleException("Нельзя изменять бронирование со статусом " + booking.getStatus());
        }
        boolean startChanged = !booking.getStartTime().equals(request.getStartTime());
        booking.setPhotographer(findPhotographer(request.getPhotographerId()));
        booking.setHall(findHall(request.getHallId()));
        booking.setSessionType(request.getSessionType());
        booking.setStartTime(request.getStartTime());
        booking.setEndTime(request.getEndTime());
        booking.setParticipants(request.getParticipants());
        booking.setComment(normalizeComment(request.getComment()));
        validateAndPrice(booking, startChanged, id);
        return toResponse(bookingRepository.save(booking));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public DeleteResponse delete(Long id) {
        Booking booking = find(id);
        if (booking.getStatus() == BookingStatus.CONFIRMED || booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessRuleException("Нельзя удалить подтверждённое или завершённое бронирование");
        }
        if (paymentRepository.existsByBookingId(id)) {
            throw new BusinessRuleException("Нельзя удалить бронирование, по которому есть платежи");
        }
        bookingRepository.delete(booking);
        return new DeleteResponse(id, true);
    }

    /** PATCH /bookings/{id}/status. */
    @Transactional
    public BookingResponse changeStatus(Long id, BookingStatus next, CurrentUser user) {
        Booking booking = find(id);
        checkAccess(booking, user);
        if (!user.role().canSetStatus(next)) {
            throw new AccessDeniedException("Роль " + user.role() + " не может установить статус " + next);
        }
        BookingStatus current = booking.getStatus();
        if (current == next) {
            throw new BusinessRuleException("Бронирование уже имеет статус " + next);
        }
        if (!current.canTransitionTo(next)) {
            throw new BusinessRuleException("Недопустимый переход статуса: " + current + " → " + next);
        }
        LocalDateTime now = LocalDateTime.now();
        if (next == BookingStatus.CONFIRMED && booking.getStartTime().isBefore(now)) {
            throw new BusinessRuleException("Нельзя подтвердить бронирование, время которого уже прошло");
        }
        if (next == BookingStatus.COMPLETED && booking.getStartTime().isAfter(now)) {
            throw new BusinessRuleException("Нельзя завершить бронирование до начала съёмки");
        }
        booking.setStatus(next);
        return toResponse(bookingRepository.save(booking));
    }

    // ---------- проверки и расчёт ----------

    private void validateAndPrice(Booking b, boolean checkFuture, Long excludeId) {
        Photographer photographer = b.getPhotographer();
        Hall hall = b.getHall();
        if (!photographer.isActive()) {
            throw new BusinessRuleException("Фотограф «" + photographer.getFullName() + "» сейчас не работает");
        }
        LocalDateTime start = b.getStartTime();
        LocalDateTime end = b.getEndTime();
        if (!end.isAfter(start)) {
            throw new BusinessRuleException("Время окончания должно быть позже времени начала");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new BusinessRuleException("Съёмка должна начинаться и заканчиваться в один день");
        }
        if (checkFuture && start.isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException("Нельзя назначить съёмку на прошедшее время");
        }
        if (start.toLocalTime().isBefore(OPEN_TIME) || end.toLocalTime().isAfter(CLOSE_TIME)) {
            throw new BusinessRuleException("Студия работает с " + OPEN_TIME + " до " + CLOSE_TIME);
        }
        long minutes = b.durationMinutes();
        if (minutes < MIN_MINUTES || minutes > MAX_MINUTES) {
            throw new BusinessRuleException("Длительность съёмки должна быть от 1 до 8 часов");
        }
        if (minutes % STEP_MINUTES != 0) {
            throw new BusinessRuleException("Длительность съёмки должна быть кратна 30 минутам");
        }
        if (b.getParticipants() > hall.getCapacity()) {
            throw new BusinessRuleException("Зал «" + hall.getName() + "» вмещает не более "
                    + hall.getCapacity() + " человек");
        }
        if (bookingRepository.countOverlappingForPhotographer(
                photographer.getId(), BookingStatus.ACTIVE, start, end, excludeId) > 0) {
            throw new BusinessRuleException("Фотограф «" + photographer.getFullName() + "» занят в это время");
        }
        if (bookingRepository.countOverlappingForHall(
                hall.getId(), BookingStatus.ACTIVE, start, end, excludeId) > 0) {
            throw new BusinessRuleException("Зал «" + hall.getName() + "» занят в это время");
        }
        b.setTotalPrice(price(b));
    }

    private BigDecimal price(Booking b) {
        BigDecimal hours = BigDecimal.valueOf(b.durationMinutes()).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        SessionType type = b.getSessionType();
        return pricing.calculate(new PricingContext(type, hours, b.getPhotographer().getHourlyRate(),
                b.getHall().getHourlyPrice(), b.getStartTime(), b.getClient().isVip()));
    }

    // ---------- вспомогательные ----------

    /** Клиент брони: для USER — из JWT (значение из запроса игнорируется), для ADMIN — из запроса. */
    private Long resolveClientId(CreateBookingRequest request, CurrentUser user) {
        if (user.role() == Role.USER) {
            return user.clientScope();
        }
        if (user.role() == Role.ADMIN) {
            if (request.getClientId() == null) {
                throw new InvalidQueryException("Для администратора укажите clientId");
            }
            return request.getClientId();
        }
        throw new AccessDeniedException("Роль " + user.role() + " не может создавать бронирования");
    }

    private void checkAccess(Booking booking, CurrentUser user) {
        if (!user.canAccess(booking)) {
            throw new AccessDeniedException("Нет доступа к этому бронированию");
        }
    }

    private Booking find(Long id) {
        return bookingRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Бронирование", id));
    }

    private Photographer findPhotographer(Long id) {
        return photographerRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Фотограф", id));
    }

    private Hall findHall(Long id) {
        return hallRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Зал", id));
    }

    private String normalizeComment(String comment) {
        return comment == null || comment.isBlank() ? null : comment.trim();
    }

    private BookingResponse toResponse(Booking b) {
        Client client = b.getClient();
        Photographer photographer = b.getPhotographer();
        Hall hall = b.getHall();
        return new BookingResponse(b.getId(),
                client.getId(), client.getFullName(),
                photographer.getId(), photographer.getFullName(),
                hall.getId(), hall.getName(),
                b.getSessionType(), b.getStatus(), b.getStartTime(), b.getEndTime(),
                b.getParticipants(), b.getTotalPrice(), b.getComment(), b.getCreatedAt());
    }
}
