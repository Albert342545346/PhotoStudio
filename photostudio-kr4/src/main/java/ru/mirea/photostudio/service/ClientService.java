package ru.mirea.photostudio.service;

import ru.mirea.photostudio.dto.ClientFilter;
import ru.mirea.photostudio.dto.ClientResponse;
import ru.mirea.photostudio.dto.CreateClientRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.UpdateClientRequest;
import ru.mirea.photostudio.exception.BusinessRuleException;
import ru.mirea.photostudio.exception.ResourceNotFoundException;
import ru.mirea.photostudio.model.Client;
import ru.mirea.photostudio.repository.BookingRepository;
import ru.mirea.photostudio.repository.ClientRepository;
import ru.mirea.photostudio.repository.UserRepository;
import ru.mirea.photostudio.util.QuerySupport;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Бизнес-правила клиентов: телефон и email уникальны; нельзя удалить клиента, у которого есть бронирования.
 */
@Service
@RequiredArgsConstructor
public class ClientService {
    private static final Map<String, String> SORT_FIELDS = QuerySupport.fields(
            "id", "id",
            "fullName", "fullName",
            "phone", "phone",
            "email", "email",
            "vip", "vip",
            "registeredAt", "registeredAt");

    private final ClientRepository clientRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public List<ClientResponse> getAll(ClientFilter f, String sort, String direction) {
        QuerySupport.checkRange(f.getRegisteredFrom(), f.getRegisteredTo(), "registeredFrom/registeredTo");
        Sort order = QuerySupport.sort(sort, direction, SORT_FIELDS);
        Specification<Client> spec = (root, query, cb) -> {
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
            if (f.getVip() != null) {
                p.add(cb.equal(root.get("vip"), f.getVip()));
            }
            if (f.getRegisteredFrom() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("registeredAt"), f.getRegisteredFrom()));
            }
            if (f.getRegisteredTo() != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalDateTime>get("registeredAt"), f.getRegisteredTo()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
        return clientRepository.findAll(spec, order).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    @PreAuthorize("hasRole('ADMIN')")
    public ClientResponse getById(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ClientResponse create(CreateClientRequest request) {
        String phone = request.getPhone().trim();
        String email = request.getEmail().trim();
        if (clientRepository.existsByPhone(phone)) {
            throw new BusinessRuleException("Клиент с телефоном " + phone + " уже существует");
        }
        if (clientRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Клиент с email " + email + " уже существует");
        }
        Client client = new Client();
        client.setFullName(request.getFullName().trim());
        client.setPhone(phone);
        client.setEmail(email);
        client.setVip(Boolean.TRUE.equals(request.getVip()));
        client.setRegisteredAt(LocalDateTime.now());
        return toResponse(clientRepository.save(client));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public ClientResponse update(Long id, UpdateClientRequest request) {
        Client client = find(id);
        String phone = request.getPhone().trim();
        String email = request.getEmail().trim();
        if (clientRepository.existsByPhoneAndIdNot(phone, id)) {
            throw new BusinessRuleException("Телефон " + phone + " уже принадлежит другому клиенту");
        }
        if (clientRepository.existsByEmailAndIdNot(email, id)) {
            throw new BusinessRuleException("Email " + email + " уже принадлежит другому клиенту");
        }
        client.setFullName(request.getFullName().trim());
        client.setPhone(phone);
        client.setEmail(email);
        client.setVip(request.getVip());
        return toResponse(clientRepository.save(client));
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public DeleteResponse delete(Long id) {
        Client client = find(id);
        if (bookingRepository.existsByClientId(id)) {
            throw new BusinessRuleException("Нельзя удалить клиента, у которого есть бронирования");
        }
        if (userRepository.existsByClientId(id)) {
            throw new BusinessRuleException("Нельзя удалить клиента, у которого есть учётная запись");
        }
        clientRepository.delete(client);
        return new DeleteResponse(id, true);
    }

    private Client find(Long id) {
        return clientRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Клиент", id));
    }

    private ClientResponse toResponse(Client c) {
        return new ClientResponse(c.getId(), c.getFullName(), c.getPhone(), c.getEmail(), c.isVip(), c.getRegisteredAt());
    }
}
