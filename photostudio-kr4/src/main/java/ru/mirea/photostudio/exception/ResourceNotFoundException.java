package ru.mirea.photostudio.exception;

/** Запрошенный объект (или связанный объект из тела запроса) не найден -> 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String entity, Long id) {
        super(entity + " не найден(а): " + id);
    }
}
