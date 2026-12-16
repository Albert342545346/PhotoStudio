package ru.mirea.photostudio.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Таблица users: учётная запись для входа в API.
 * password хранит только хеш BCrypt. Для роли USER заполнен client_id (профиль клиента),
 * для PHOTOGRAPHER — photographer_id; у ADMIN оба поля пустые.
 */
@Getter
@Setter
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(name = "username", nullable = false, unique = true, length = 100)
    private String username;

    @NotBlank
    @Size(max = 100)
    @Column(name = "password", nullable = false, length = 100)
    private String password;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role = Role.USER;

    @Column(name = "client_id", unique = true)
    private Long clientId;

    @Column(name = "photographer_id", unique = true)
    private Long photographerId;
}
