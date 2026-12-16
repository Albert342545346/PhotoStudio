package ru.mirea.photostudio;

import ru.mirea.photostudio.model.Client;
import ru.mirea.photostudio.repository.ClientRepository;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Проверка ограничений JPA-модели при сохранении через репозиторий (без HTTP).
 * Требует запущенный PostgreSQL с базой photostudio.
 */
@SpringBootTest(properties = "app.jwt.secret=7INgY7bc82zKrE9fkQiih/MdrXkahEvE5glkHjB83TM=") // тестовый ключ JWT, не рабочий
@Transactional
class ClientEntityValidationTest {
    @Autowired
    private ClientRepository clientRepository;

    @Test
    void rejectsBlankFullNameWhenSavingEntity() {
        Client client = new Client();
        client.setFullName(" ");
        client.setPhone("+79990000001");
        client.setEmail("validation-test@example.com");
        client.setRegisteredAt(LocalDateTime.now());

        var ex = assertThrows(ConstraintViolationException.class,
                () -> clientRepository.saveAndFlush(client));
        assertTrue(ex.getConstraintViolations().stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("fullName")));
    }
}
