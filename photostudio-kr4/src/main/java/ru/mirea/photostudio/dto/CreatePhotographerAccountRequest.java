package ru.mirea.photostudio.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Администратор создаёт учётную запись для существующего фотографа (роль PHOTOGRAPHER назначает сервер). */
@Getter
@Setter
public class CreatePhotographerAccountRequest {
    @NotBlank(message = "Укажите логин")
    @Size(min = 3, max = 100, message = "Логин должен содержать от 3 до 100 символов")
    @Pattern(regexp = "[A-Za-z0-9_]+", message = "В логине допустимы латинские буквы, цифры и знак _")
    private String username;

    @NotBlank(message = "Укажите пароль")
    @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов")
    @Pattern(regexp = "[\\x21-\\x7E]+", message = "Используйте латиницу, цифры и символы ASCII без пробелов")
    private String password;

    @NotNull(message = "Укажите ID фотографа")
    @Positive(message = "ID фотографа должен быть больше нуля")
    private Long photographerId;
}
