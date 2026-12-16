package ru.mirea.photostudio.service;

import ru.mirea.photostudio.dto.CreateHallRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.HallFilter;
import ru.mirea.photostudio.dto.HallResponse;
import ru.mirea.photostudio.dto.UpdateHallRequest;
import ru.mirea.photostudio.exception.BusinessRuleException;
import ru.mirea.photostudio.exception.ResourceNotFoundException;
import ru.mirea.photostudio.model.Hall;
import ru.mirea.photostudio.repository.BookingRepository;
import ru.mirea.photostudio.repository.HallRepository;
import ru.mirea.photostudio.util.QuerySupport;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Бизнес-правила залов: название уникально; нельзя удалить зал, в котором есть бронирования. */
@Service
@RequiredArgsConstructor
public class HallService {
    private static final Map<String, String> SORT_FIELDS = QuerySupport.fields(
            "id", "id",
            "name", "name",
            "capacity", "capacity",
            "hourlyPrice", "hourlyPrice",
            "description", "description");

    private final HallRepository hallRepository;
    private final BookingRepository bookingRepository;

    @Transactional(readOnly = true)
    public List<HallResponse> getAll(HallFilter f, String sort, String direction) {
        QuerySupport.checkRange(f.getCapacityMin(), f.getCapacityMax(), "capacityMin/capacityMax");
        QuerySupport.checkRange(f.getHourlyPriceMin(), f.getHourlyPriceMax(), "hourlyPriceMin/hourlyPriceMax");
        Sort order = QuerySupport.sort(sort, direction, SORT_FIELDS);
        Specification<Hall> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.getId() != null) {
                p.add(cb.equal(root.get("id"), f.getId()));
            }
            if (QuerySupport.has(f.getName())) {
                p.add(QuerySupport.contains(cb, root.<String>get("name"), f.getName()));
            }
            if (f.getCapacityMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<Integer>get("capacity"), f.getCapacityMin()));
            }
            if (f.getCapacityMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<Integer>get("capacity"), f.getCapacityMax()));
            }
            if (f.getHourlyPriceMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("hourlyPrice"), f.getHourlyPriceMin()));
            }
            if (f.getHourlyPriceMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("hourlyPrice"), f.getHourlyPriceMax()));
            }
            if (QuerySupport.has(f.getDescription())) {
                p.add(QuerySupport.contains(cb, root.<String>get("description"), f.getDescription()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return hallRepository.findAll(spec, order).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public HallResponse getById(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public HallResponse create(CreateHallRequest request) {
        String name = request.getName().trim();
        if (hallRepository.existsByName(name)) {
            throw new BusinessRuleException("Зал с названием «" + name + "» уже существует");
        }
        Hall hall = new Hall();
        fill(hall, name, request.getCapacity(), request.getHourlyPrice(), request.getDescription());
        return toResponse(hallRepository.save(hall));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public HallResponse update(Long id, UpdateHallRequest request) {
        Hall hall = find(id);
        String name = request.getName().trim();
        if (hallRepository.existsByNameAndIdNot(name, id)) {
            throw new BusinessRuleException("Название «" + name + "» уже занято другим залом");
        }
        fill(hall, name, request.getCapacity(), request.getHourlyPrice(), request.getDescription());
        return toResponse(hallRepository.save(hall));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public DeleteResponse delete(Long id) {
        Hall hall = find(id);
        if (bookingRepository.existsByHallId(id)) {
            throw new BusinessRuleException("Нельзя удалить зал, в котором есть бронирования");
        }
        hallRepository.delete(hall);
        return new DeleteResponse(id, true);
    }

    private void fill(Hall hall, String name, Integer capacity, BigDecimal hourlyPrice, String description) {
        hall.setName(name);
        hall.setCapacity(capacity);
        hall.setHourlyPrice(hourlyPrice);
        hall.setDescription(description == null || description.isBlank() ? null : description.trim());
    }

    private Hall find(Long id) {
        return hallRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Зал", id));
    }

    private HallResponse toResponse(Hall h) {
        return new HallResponse(h.getId(), h.getName(), h.getCapacity(), h.getHourlyPrice(), h.getDescription());
    }
}
