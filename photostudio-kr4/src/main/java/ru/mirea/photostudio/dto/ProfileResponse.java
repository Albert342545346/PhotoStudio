package ru.mirea.photostudio.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import ru.mirea.photostudio.model.Role;

/** Данные учётной записи без пароля и хеша. clientId — для USER, photographerId — для PHOTOGRAPHER. */
@Getter
@AllArgsConstructor
public class ProfileResponse {
    private final Long id;
    private final String username;
    private final Role role;
    private final Long clientId;
    private final Long photographerId;
}
