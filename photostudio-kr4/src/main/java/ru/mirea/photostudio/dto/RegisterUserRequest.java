package ru.mirea.photostudio.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** Самостоятельная регистрация клиента. Роль (USER) назначает сервер, поле role в JSON игнорируется. */
@Getter
@Setter
public class RegisterUserRequest {
    @NotBlank(message = "Укажите логин")
    @Size(min = 3, max = 100, message = "Логин должен содержать от 3 до 100 символов")
    @Pattern(regexp = "[A-Za-z0-9_]+", message = "В логине допустимы латинские буквы, цифры и знак _")
    private String username;

    @NotBlank(message = "Укажите пароль")
    @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов")
    @Pattern(regexp = "[\\x21-\\x7E]+", message = "Используйте латиницу, цифры и символы ASCII без пробелов")
    private String password;

    @NotBlank(message = "Укажите ФИО")
    @Size(max = 100, message = "ФИО не должно быть длиннее 100 символов")
    private String fullName;

    @NotBlank(message = "Укажите телефон")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Телефон: 10–15 цифр, можно с ведущим +")
    private String phone;

    @NotBlank(message = "Укажите email")
    @Email(message = "Некорректный email")
    @Size(max = 100, message = "Email не должен быть длиннее 100 символов")
    private String email;
}
