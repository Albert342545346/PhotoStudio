package ru.mirea.photostudio.dto;

import ru.mirea.photostudio.model.SessionType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class UpdatePhotographerRequest {
    @NotBlank(message = "Укажите ФИО фотографа")
    @Size(max = 100, message = "ФИО не должно быть длиннее 100 символов")
    private String fullName;

    @NotBlank(message = "Укажите телефон")
    @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Телефон: 10–15 цифр, можно с ведущим +")
    private String phone;

    @NotBlank(message = "Укажите email")
    @Email(message = "Некорректный email")
    @Size(max = 100, message = "Email не должен быть длиннее 100 символов")
    private String email;

    @NotNull(message = "Укажите специализацию")
    private SessionType specialization;

    @NotNull(message = "Укажите ставку за час")
    @Positive(message = "Ставка должна быть больше нуля")
    @Digits(integer = 8, fraction = 2, message = "Ставка: до 8 цифр до запятой и 2 после")
    private BigDecimal hourlyRate;

    @NotNull(message = "Укажите, работает ли фотограф")
    private Boolean active;
}
