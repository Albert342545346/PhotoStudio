package ru.mirea.photostudio.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class UpdateHallRequest {
    @NotBlank(message = "Укажите название зала")
    @Size(max = 100, message = "Название не должно быть длиннее 100 символов")
    private String name;

    @NotNull(message = "Укажите вместимость")
    @Positive(message = "Вместимость должна быть больше нуля")
    private Integer capacity;

    @NotNull(message = "Укажите цену за час")
    @PositiveOrZero(message = "Цена не может быть отрицательной")
    @Digits(integer = 8, fraction = 2, message = "Цена: до 8 цифр до запятой и 2 после")
    private BigDecimal hourlyPrice;

    @Size(max = 255, message = "Описание не должно быть длиннее 255 символов")
    private String description;
}
