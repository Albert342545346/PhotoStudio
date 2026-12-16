package ru.mirea.photostudio.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {
    @NotBlank(message = "Укажите логин")
    private String username;

    @NotBlank(message = "Укажите пароль")
    private String password;
}
