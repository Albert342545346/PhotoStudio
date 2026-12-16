package ru.mirea.photostudio.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateClientRequest {
    @NotBlank(message = "Укажите ФИО клиента")
    @Size(max = 100, message = "ФИО не должно быть длиннее 100 символов")
    private String fullName;

    @NotBlank(message = "Укажите телефон")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Телефон: 10–15 цифр, можно с ведущим +")
    private String phone;

    @NotBlank(message = "Укажите email")
    @Email(message = "Некорректный email")
    @Size(max = 100, message = "Email не должен быть длиннее 100 символов")
    private String email;

    @NotNull(message = "Укажите признак VIP")
    private Boolean vip;
}
