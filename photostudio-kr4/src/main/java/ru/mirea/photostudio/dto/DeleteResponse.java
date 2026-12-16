package ru.mirea.photostudio.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/** Результат удаления: id удалённого объекта и подтверждение. */
@Getter
@AllArgsConstructor
public class DeleteResponse {
    private final Long id;
    private final boolean deleted;
}
