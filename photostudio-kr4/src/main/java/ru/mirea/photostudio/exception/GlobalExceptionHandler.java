package ru.mirea.photostudio.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Map;

/** Единый формат ошибок API (ProblemDetail) для всех контроллеров. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // ---------- 400 Bad Request ----------

    /** Не прошли проверки полей DTO в теле запроса. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleBodyValidation(MethodArgumentNotValidException ex) {
        var errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> fieldError(error.getField(), error))
                .toList();
        return validationProblem("Проверьте поля запроса", errors);
    }

    /** Не прошли ограничения параметров метода контроллера (путь, строка запроса) и тела. */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail handleMethodValidation(HandlerMethodValidationException ex) {
        if (ex.isForReturnValue()) {
            return ProblemDetail.forStatusAndDetail(
                    HttpStatus.INTERNAL_SERVER_ERROR, "Ошибка подготовки ответа");
        }
        var parameterErrors = ex.getParameterValidationResults().stream()
                .flatMap(result -> {
                    var parameter = result.getMethodParameter();
                    String name = parameter.getParameterName();
                    String field = name != null ? name : "arg" + parameter.getParameterIndex();
                    return result.getResolvableErrors().stream()
                            .map(error -> fieldError(error instanceof FieldError e ? e.getField() : field, error));
                })
                .toList();
        return validationProblem("Проверьте параметры запроса", parameterErrors);
    }

    /** Некорректный JSON, неизвестное значение enum, неверный формат даты в теле. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Проверьте JSON и допустимые значения полей (формат даты: 2026-12-01T10:00:00)");
    }

    /** Строку из пути или параметров нельзя преобразовать в нужный тип (abc вместо числа, UNKNOWN вместо enum). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Неверный тип или значение параметра " + ex.getName());
    }

    /** Неизвестное поле сортировки, неверное направление, диапазон «от» больше «до». */
    @ExceptionHandler(InvalidQueryException.class)
    public ProblemDetail handleInvalidQuery(InvalidQueryException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    // ---------- 401 Unauthorized ----------

    /**
     * Ошибка входа (AuthService) и недоступный пользователь токена. Сообщение одинаковое для неверного пароля
     * и неизвестного логина. Ошибки самого JWT возникают в фильтрах Spring Security — сюда не попадают.
     * AccessDeniedException (403) здесь намеренно не перехватывается: ответ формирует Spring Security.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail handleAuthentication() {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED, "Неверные учётные данные или пользователь недоступен");
    }

    // ---------- 404 Not Found ----------

    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // ---------- 409 Conflict ----------

    /** Занятый логин при регистрации. */
    @ExceptionHandler(UsernameAlreadyExistsException.class)
    public ProblemDetail handleUsernameConflict(UsernameAlreadyExistsException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    /** Страховка на случай гонки: уникальность или внешний ключ нарушены на уровне БД. Текст SQL клиенту не отдаём. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Нарушение целостности данных: {}", ex.getMostSpecificCause().getMessage());
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Операция нарушает ограничения базы данных (дубликат или связанные записи)");
    }

    // ---------- вспомогательные методы ----------

    private Map<String, String> fieldError(String field, MessageSourceResolvable error) {
        String message = error.getDefaultMessage();
        return Map.of("field", field, "message", message != null ? message : "Неверное значение");
    }

    private ProblemDetail validationProblem(String detail, List<Map<String, String>> errors) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        problem.setProperty("errors", errors);
        return problem;
    }
}
