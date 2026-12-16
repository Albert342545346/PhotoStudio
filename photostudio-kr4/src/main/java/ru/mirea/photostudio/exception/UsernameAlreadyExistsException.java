package ru.mirea.photostudio.exception;

/** Логин уже занят -> 409. */
public class UsernameAlreadyExistsException extends RuntimeException {
    public UsernameAlreadyExistsException(String username) {
        super("Логин уже занят: " + username);
    }
}
