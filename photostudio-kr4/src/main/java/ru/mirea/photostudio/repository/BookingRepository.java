package ru.mirea.photostudio.repository;

import ru.mirea.photostudio.model.Booking;
import ru.mirea.photostudio.model.BookingStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    /** Список сразу с клиентом, фотографом и залом: в ответе нужны их имена, лишних запросов не будет. */
    @Override
    @EntityGraph(attributePaths = {"client", "photographer", "hall"})
    List<Booking> findAll(Specification<Booking> spec, Sort sort);

    boolean existsByClientId(Long clientId);

    boolean existsByPhotographerId(Long photographerId);

    boolean existsByHallId(Long hallId);

    /** Есть ли у фотографа бронирования в указанных статусах, которые ещё не закончились. */
    boolean existsByPhotographerIdAndStatusInAndEndTimeAfter(Long photographerId,
                                                             Collection<BookingStatus> statuses,
                                                             LocalDateTime time);

    /** Сколько активных бронирований фотографа пересекаются с интервалом (кроме бронирования excludeId). */
    @Query("select count(b) from Booking b where b.photographer.id = :photographerId "
            + "and b.status in :statuses and b.startTime < :end and b.endTime > :start and b.id <> :excludeId")
    long countOverlappingForPhotographer(@Param("photographerId") Long photographerId,
                                         @Param("statuses") Collection<BookingStatus> statuses,
                                         @Param("start") LocalDateTime start,
                                         @Param("end") LocalDateTime end,
                                         @Param("excludeId") Long excludeId);

    /** То же для зала. */
    @Query("select count(b) from Booking b where b.hall.id = :hallId "
            + "and b.status in :statuses and b.startTime < :end and b.endTime > :start and b.id <> :excludeId")
    long countOverlappingForHall(@Param("hallId") Long hallId,
                                 @Param("statuses") Collection<BookingStatus> statuses,
                                 @Param("start") LocalDateTime start,
                                 @Param("end") LocalDateTime end,
                                 @Param("excludeId") Long excludeId);
}
