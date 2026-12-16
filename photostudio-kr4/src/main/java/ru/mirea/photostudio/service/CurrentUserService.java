package ru.mirea.photostudio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.photostudio.dto.ProfileResponse;
import ru.mirea.photostudio.model.Role;
import ru.mirea.photostudio.model.User;
import ru.mirea.photostudio.repository.UserRepository;
import ru.mirea.photostudio.security.CurrentUser;

import java.util.List;

/** Текущий пользователь по проверенному JWT: sub -> ID пользователя, роль из токена, связи с клиентом/фотографом из БД. */
@Service
@RequiredArgsConstructor
public class CurrentUserService {
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public CurrentUser resolve(Jwt jwt) {
        User user = load(jwt);
        return new CurrentUser(user.getId(), user.getUsername(), roleFromToken(jwt),
                user.getClientId(), user.getPhotographerId());
    }

    /** GET /users/me: актуальные данные из БД (роль в БД может отличаться от роли в старом токене). */
    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Jwt jwt) {
        User user = load(jwt);
        return new ProfileResponse(user.getId(), user.getUsername(), user.getRole(),
                user.getClientId(), user.getPhotographerId());
    }

    private User load(Jwt jwt) {
        Long userId = Long.valueOf(jwt.getSubject());
        return userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("Пользователь недоступен"));
    }

    private Role roleFromToken(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null || roles.isEmpty()) {
            throw new BadCredentialsException("В токене нет роли");
        }
        try {
            return Role.valueOf(roles.get(0));
        } catch (IllegalArgumentException ex) {
            throw new BadCredentialsException("Неизвестная роль в токене");
        }
    }
}
