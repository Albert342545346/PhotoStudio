package ru.mirea.photostudio.controller;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.mirea.photostudio.dto.ClientFilter;
import ru.mirea.photostudio.dto.ClientResponse;
import ru.mirea.photostudio.dto.CreateClientRequest;
import ru.mirea.photostudio.dto.DeleteResponse;
import ru.mirea.photostudio.dto.UpdateClientRequest;
import ru.mirea.photostudio.service.ClientService;

import java.time.LocalDateTime;
import java.util.List;

/**
 * CRUD для /clients. Список: необязательные фильтры (применяются совместно) + sort/direction.
 */
@RestController
@RequestMapping("/clients")
@RequiredArgsConstructor
public class ClientController {
    private final ClientService clientService;

    @GetMapping
    public List<ClientResponse> getAll(
            @RequestParam(name = "id", required = false) @Positive(message = "ID должен быть больше нуля") Long id,
            @RequestParam(name = "fullName", required = false) @Size(max = 100, message = "Не длиннее 100 символов") String fullName,
            @RequestParam(name = "phone", required = false) @Size(max = 20, message = "Не длиннее 20 символов") String phone,
            @RequestParam(name = "email", required = false) @Size(max = 100, message = "Не длиннее 100 символов") String email,
            @RequestParam(name = "vip", required = false) Boolean vip,
            @RequestParam(name = "registeredFrom", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime registeredFrom,
            @RequestParam(name = "registeredTo", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime registeredTo,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "direction", required = false) String direction) {
        ClientFilter filter = ClientFilter.builder()
                .id(id)
                .fullName(fullName)
                .phone(phone)
                .email(email)
                .vip(vip)
                .registeredFrom(registeredFrom)
                .registeredTo(registeredTo)
                .build();
        return clientService.getAll(filter, sort, direction);
    }

    @GetMapping("/{id}")
    public ClientResponse getById(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id) {
        return clientService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClientResponse create(@Valid @RequestBody CreateClientRequest request) {
        return clientService.create(request);
    }

    @PutMapping("/{id}")
    public ClientResponse update(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id,
            @Valid @RequestBody UpdateClientRequest request) {
        return clientService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public DeleteResponse delete(
            @PathVariable("id") @Positive(message = "ID должен быть больше нуля") Long id) {
        return clientService.delete(id);
    }
}
