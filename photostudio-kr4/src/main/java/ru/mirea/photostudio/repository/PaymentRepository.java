package ru.mirea.photostudio.repository;

import ru.mirea.photostudio.model.Payment;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long>, JpaSpecificationExecutor<Payment> {

    @Override
    @EntityGraph(attributePaths = {"booking"})
    List<Payment> findAll(Specification<Payment> spec, Sort sort);

    boolean existsByBookingId(Long bookingId);

    /** Сумма платежей по бронированию без платежа excludeId (null, если платежей нет). */
    @Query("select sum(p.amount) from Payment p where p.booking.id = :bookingId and p.id <> :excludeId")
    BigDecimal sumByBookingExcluding(@Param("bookingId") Long bookingId, @Param("excludeId") Long excludeId);
}
