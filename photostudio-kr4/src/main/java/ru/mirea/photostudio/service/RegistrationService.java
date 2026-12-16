package ru.mirea.photostudio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.photostudio.dto.ProfileResponse;
import ru.mirea.photostudio.dto.RegisterUserRequest;
import ru.mirea.photostudio.exception.BusinessRuleException;
import ru.mirea.photostudio.exception.UsernameAlreadyExistsException;
import ru.mirea.photostudio.model.Client;
import ru.mirea.photostudio.model.Role;
import ru.mirea.photostudio.model.User;
import ru.mirea.photostudio.repository.ClientRepository;
import ru.mirea.photostudio.repository.UserRepository;

import java.time.LocalDateTime;

/**
 * Регистрация клиента: создаёт профиль клиента (clients) и учётную запись (users) с ролью USER в одной транзакции.
 * В БД сохраняется только BCrypt-хеш пароля. Роль не передаётся клиентом — назначает сервер.
 */
@Service
@RequiredArgsConstructor
public class RegistrationService {
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public ProfileResponse register(RegisterUserRequest request) {
        String username = request.getUsername();
        String phone = request.getPhone().trim();
        String email = request.getEmail().trim();
        if (userRepository.existsByUsername(username)) {
            throw new UsernameAlreadyExistsException(username);
        }
        if (clientRepository.existsByPhone(phone)) {
            throw new BusinessRuleException("Клиент с телефоном " + phone + " уже существует");
        }
        if (clientRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Клиент с email " + email + " уже существует");
        }

        Client client = new Client();
        client.setFullName(request.getFullName().trim());
        client.setPhone(phone);
        client.setEmail(email);
        client.setVip(false);
        client.setRegisteredAt(LocalDateTime.now());
        client = clientRepository.save(client);

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.USER);
        user.setClientId(client.getId());
        user = userRepository.save(user);

        return new ProfileResponse(user.getId(), user.getUsername(), user.getRole(), user.getClientId(), null);
    }
}
