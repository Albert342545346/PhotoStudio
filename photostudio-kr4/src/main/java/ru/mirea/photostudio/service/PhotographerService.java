package ru.mirea.photostudio.service;

import ru.mirea.photostudio.dto.CreatePhotographerRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.PhotographerFilter;
import ru.mirea.photostudio.dto.PhotographerResponse;
import ru.mirea.photostudio.dto.UpdatePhotographerRequest;
import ru.mirea.photostudio.exception.BusinessRuleException;
import ru.mirea.photostudio.exception.ResourceNotFoundException;
import ru.mirea.photostudio.model.BookingStatus;
import ru.mirea.photostudio.model.Photographer;
import ru.mirea.photostudio.repository.BookingRepository;
import ru.mirea.photostudio.repository.PhotographerRepository;
import ru.mirea.photostudio.repository.UserRepository;
import ru.mirea.photostudio.util.QuerySupport;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Бизнес-правила фотографов: телефон и email уникальны; нельзя перевести в «не работает» фотографа
 * с активными будущими бронированиями; нельзя удалить фотографа, у которого есть бронирования.
 */
@Service
@RequiredArgsConstructor
public class PhotographerService {
    private static final Map<String, String> SORT_FIELDS = QuerySupport.fields(
            "id", "id",
            "fullName", "fullName",
            "phone", "phone",
            "email", "email",
            "specialization", "specialization",
            "hourlyRate", "hourlyRate",
            "active", "active");

    private final PhotographerRepository photographerRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<PhotographerResponse> getAll(PhotographerFilter f, String sort, String direction) {
        QuerySupport.checkRange(f.getHourlyRateMin(), f.getHourlyRateMax(), "hourlyRateMin/hourlyRateMax");
        Sort order = QuerySupport.sort(sort, direction, SORT_FIELDS);
        Specification<Photographer> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.getId() != null) {
                p.add(cb.equal(root.get("id"), f.getId()));
            }
            if (QuerySupport.has(f.getFullName())) {
                p.add(QuerySupport.contains(cb, root.<String>get("fullName"), f.getFullName()));
            }
            if (QuerySupport.has(f.getPhone())) {
                p.add(QuerySupport.contains(cb, root.<String>get("phone"), f.getPhone()));
            }
            if (QuerySupport.has(f.getEmail())) {
                p.add(QuerySupport.contains(cb, root.<String>get("email"), f.getEmail()));
            }
            if (f.getSpecialization() != null) {
                p.add(cb.equal(root.get("specialization"), f.getSpecialization()));
            }
            if (f.getHourlyRateMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("hourlyRate"), f.getHourlyRateMin()));
            }
            if (f.getHourlyRateMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("hourlyRate"), f.getHourlyRateMax()));
            }
            if (f.getActive() != null) {
                p.add(cb.equal(root.get("active"), f.getActive()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return photographerRepository.findAll(spec, order).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PhotographerResponse getById(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public PhotographerResponse create(CreatePhotographerRequest request) {
        String phone = request.getPhone().trim();
        String email = request.getEmail().trim();
        if (photographerRepository.existsByPhone(phone)) {
            throw new BusinessRuleException("Фотограф с телефоном " + phone + " уже существует");
        }
        if (photographerRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Фотограф с email " + email + " уже существует");
        }
        Photographer photographer = new Photographer();
        photographer.setFullName(request.getFullName().trim());
        photographer.setPhone(phone);
        photographer.setEmail(email);
        photographer.setSpecialization(request.getSpecialization());
        photographer.setHourlyRate(request.getHourlyRate());
        photographer.setActive(request.getActive() == null || request.getActive());
        return toResponse(photographerRepository.save(photographer));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public PhotographerResponse update(Long id, UpdatePhotographerRequest request) {
        Photographer photographer = find(id);
        String phone = request.getPhone().trim();
        String email = request.getEmail().trim();
        if (photographerRepository.existsByPhoneAndIdNot(phone, id)) {
            throw new BusinessRuleException("Телефон " + phone + " уже принадлежит другому фотографу");
        }
        if (photographerRepository.existsByEmailAndIdNot(email, id)) {
            throw new BusinessRuleException("Email " + email + " уже принадлежит другому фотографу");
        }
        if (photographer.isActive() && !request.getActive()
                && bookingRepository.existsByPhotographerIdAndStatusInAndEndTimeAfter(
                        id, BookingStatus.ACTIVE, LocalDateTime.now())) {
            throw new BusinessRuleException(
                    "Нельзя перевести фотографа в «не работает»: у него есть активные будущие бронирования");
        }
        photographer.setFullName(request.getFullName().trim());
        photographer.setPhone(phone);
        photographer.setEmail(email);
        photographer.setSpecialization(request.getSpecialization());
        photographer.setHourlyRate(request.getHourlyRate());
        photographer.setActive(request.getActive());
        return toResponse(photographerRepository.save(photographer));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public DeleteResponse delete(Long id) {
        Photographer photographer = find(id);
        if (bookingRepository.existsByPhotographerId(id)) {
            throw new BusinessRuleException("Нельзя удалить фотографа, у которого есть бронирования");
        }
        if (userRepository.existsByPhotographerId(id)) {
            throw new BusinessRuleException("Нельзя удалить фотографа, у которого есть учётная запись");
        }
        photographerRepository.delete(photographer);
        return new DeleteResponse(id, true);
    }

    private Photographer find(Long id) {
        return photographerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Фотограф", id));
    }

    private PhotographerResponse toResponse(Photographer p) {
        return new PhotographerResponse(p.getId(), p.getFullName(), p.getPhone(), p.getEmail(),
                p.getSpecialization(), p.getHourlyRate(), p.isActive());
    }
}
