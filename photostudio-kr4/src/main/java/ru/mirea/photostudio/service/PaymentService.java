package ru.mirea.photostudio.service;

import ru.mirea.photostudio.dto.CreatePaymentRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.PaymentFilter;
import ru.mirea.photostudio.dto.PaymentResponse;
import ru.mirea.photostudio.dto.UpdatePaymentRequest;
import ru.mirea.photostudio.exception.BusinessRuleException;
import ru.mirea.photostudio.exception.ResourceNotFoundException;
import ru.mirea.photostudio.model.Booking;
import ru.mirea.photostudio.model.BookingStatus;
import ru.mirea.photostudio.model.Payment;
import ru.mirea.photostudio.repository.BookingRepository;
import ru.mirea.photostudio.repository.PaymentRepository;
import ru.mirea.photostudio.security.CurrentUser;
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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Бизнес-правила платежей (нарушение -> 409): платёж нельзя принять по отменённому бронированию, сумма не может
 * превышать остаток к оплате, платёж по завершённому/отменённому бронированию нельзя изменить или удалить (завершённого).
 * <p>
 * Права (КР 4; нарушение -> 403): читать платежи может любой вошедший, но USER и PHOTOGRAPHER видят только платежи
 * по своим бронированиям; создавать, изменять и удалять платежи — только ADMIN.
 */
@Service
@RequiredArgsConstructor
public class PaymentService {
    private static final Map<String, String> SORT_FIELDS = QuerySupport.fields(
            "id", "id",
            "bookingId", "booking.id",
            "amount", "amount",
            "method", "method",
            "paidAt", "paidAt");

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;

    @Transactional(readOnly = true)
    public List<PaymentResponse> getAll(PaymentFilter f, String sort, String direction, CurrentUser user) {
        QuerySupport.checkRange(f.getAmountMin(), f.getAmountMax(), "amountMin/amountMax");
        QuerySupport.checkRange(f.getPaidFrom(), f.getPaidTo(), "paidFrom/paidTo");
        Sort order = QuerySupport.sort(sort, direction, SORT_FIELDS);
        Long ownClientId = user.clientScope();
        Long ownPhotographerId = user.photographerScope();
        Specification<Payment> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (ownClientId != null) {
                p.add(cb.equal(root.get("booking").get("client").get("id"), ownClientId));
            }
            if (ownPhotographerId != null) {
                p.add(cb.equal(root.get("booking").get("photographer").get("id"), ownPhotographerId));
            }
            if (f.getId() != null) {
                p.add(cb.equal(root.get("id"), f.getId()));
            }
            if (f.getBookingId() != null) {
                p.add(cb.equal(root.get("booking").get("id"), f.getBookingId()));
            }
            if (f.getAmountMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("amount"), f.getAmountMin()));
            }
            if (f.getAmountMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("amount"), f.getAmountMax()));
            }
            if (f.getMethod() != null) {
                p.add(cb.equal(root.get("method"), f.getMethod()));
            }
            if (f.getPaidFrom() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("paidAt"), f.getPaidFrom()));
            }
            if (f.getPaidTo() != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalDateTime>get("paidAt"), f.getPaidTo()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return paymentRepository.findAll(spec, order).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse getById(Long id, CurrentUser user) {
        Payment payment = find(id);
        if (!user.canAccess(payment.getBooking())) {
            throw new AccessDeniedException("Нет доступа к этому платежу");
        }
        return toResponse(payment);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public PaymentResponse create(CreatePaymentRequest request) {
        Booking booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Бронирование", request.getBookingId()));
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("Нельзя принять платёж по отменённому бронированию");
        }
        checkAmount(booking, request.getAmount(), 0L);
        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setAmount(request.getAmount());
        payment.setMethod(request.getMethod());
        payment.setPaidAt(LocalDateTime.now());
        return toResponse(paymentRepository.save(payment));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public PaymentResponse update(Long id, UpdatePaymentRequest request) {
        Payment payment = find(id);
        Booking booking = payment.getBooking();
        if (booking.getStatus().isFinal()) {
            throw new BusinessRuleException("Нельзя изменять платёж по бронированию со статусом " + booking.getStatus());
        }
        checkAmount(booking, request.getAmount(), id);
        payment.setAmount(request.getAmount());
        payment.setMethod(request.getMethod());
        return toResponse(paymentRepository.save(payment));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public DeleteResponse delete(Long id) {
        Payment payment = find(id);
        if (payment.getBooking().getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessRuleException("Нельзя удалить платёж по завершённому бронированию");
        }
        paymentRepository.delete(payment);
        return new DeleteResponse(id, true);
    }

    /** Сумма не должна превышать остаток к оплате (платёж excludeId в остаток не входит). */
    private void checkAmount(Booking booking, BigDecimal amount, Long excludeId) {
        BigDecimal paid = paymentRepository.sumByBookingExcluding(booking.getId(), excludeId);
        BigDecimal remaining = booking.getTotalPrice().subtract(paid == null ? BigDecimal.ZERO : paid);
        if (amount.compareTo(remaining) > 0) {
            throw new BusinessRuleException("Сумма платежа превышает остаток к оплате (" + remaining + ")");
        }
    }

    private Payment find(Long id) {
        return paymentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Платёж", id));
    }

    private PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(p.getId(), p.getBooking().getId(), p.getAmount(), p.getMethod(), p.getPaidAt());
    }
}
