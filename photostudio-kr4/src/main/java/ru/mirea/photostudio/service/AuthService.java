package ru.mirea.photostudio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.photostudio.dto.LoginRequest;
import ru.mirea.photostudio.dto.TokenResponse;
import ru.mirea.photostudio.model.User;
import ru.mirea.photostudio.repository.UserRepository;

/** Вход: пароль проверяет AuthenticationManager (UserDetailsService + BCrypt), затем выдаётся JWT. */
@Service
@RequiredArgsConstructor
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final TokenService tokenService;

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        request.getUsername(), request.getPassword()));
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Неверный логин или пароль"));
        return tokenService.issue(user);
    }
}
