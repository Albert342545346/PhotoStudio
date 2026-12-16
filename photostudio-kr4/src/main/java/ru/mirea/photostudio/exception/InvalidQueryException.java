package ru.mirea.photostudio.exception;

/** Неверное поле/направление сортировки или противоречивые параметры фильтра -> 400. */
public class InvalidQueryException extends RuntimeException {
    public InvalidQueryException(String message) {
        super(message);
    }
}
