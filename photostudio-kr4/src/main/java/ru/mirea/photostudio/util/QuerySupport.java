package ru.mirea.photostudio.util;

import ru.mirea.photostudio.exception.InvalidQueryException;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Общие помощники для сортировки и фильтрации списков. */
public final class QuerySupport {
    private QuerySupport() {
    }

    /** Допустимые поля сортировки: пары «имя в API», «путь в сущности» (порядок сохраняется для сообщения об ошибке). */
    public static Map<String, String> fields(String... pairs) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        return map;
    }

    /** sort по умолчанию — id, direction по умолчанию — asc. Неверные значения -> InvalidQueryException (400). */
    public static Sort sort(String sort, String direction, Map<String, String> allowed) {
        String field = (sort == null || sort.isBlank()) ? "id" : sort.trim();
        String path = allowed.get(field);
        if (path == null) {
            throw new InvalidQueryException("Недопустимое поле сортировки «" + field
                    + "». Допустимые поля: " + String.join(", ", allowed.keySet()));
        }
        Sort.Direction dir;
        if (direction == null || direction.isBlank() || direction.trim().equalsIgnoreCase("asc")) {
            dir = Sort.Direction.ASC;
        } else if (direction.trim().equalsIgnoreCase("desc")) {
            dir = Sort.Direction.DESC;
        } else {
            throw new InvalidQueryException("Недопустимое направление сортировки «" + direction
                    + "». Допустимые значения: asc, desc");
        }
        Sort result = Sort.by(dir, path);
        // Для одинаковых значений порядок стабилен: затем по id по возрастанию.
        return field.equals("id") ? result : result.and(Sort.by(Sort.Direction.ASC, "id"));
    }

    /** Поиск по части строки без учёта регистра. Спецсимволы LIKE экранируются. */
    public static Predicate contains(CriteriaBuilder cb, Expression<String> expression, String value) {
        String escaped = value.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return cb.like(cb.lower(expression), "%" + escaped + "%", '\\');
    }

    public static boolean has(String value) {
        return value != null && !value.isBlank();
    }

    public static void checkRange(BigDecimal from, BigDecimal to, String name) {
        if (from != null && to != null && from.compareTo(to) > 0) {
            throw new InvalidQueryException("Диапазон «" + name + "»: минимум не может быть больше максимума");
        }
    }

    public static void checkRange(Integer from, Integer to, String name) {
        if (from != null && to != null && from > to) {
            throw new InvalidQueryException("Диапазон «" + name + "»: минимум не может быть больше максимума");
        }
    }

    public static void checkRange(LocalDateTime from, LocalDateTime to, String name) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new InvalidQueryException("Интервал «" + name + "»: начало не может быть позже окончания");
        }
    }
}
