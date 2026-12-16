package ru.mirea.photostudio.exception;

/** Операция противоречит текущему состоянию данных или правилу предметной области -> 409. */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
