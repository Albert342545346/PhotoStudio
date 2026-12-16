package ru.mirea.photostudio.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.mirea.photostudio.dto.CreatePhotographerAccountRequest;
import ru.mirea.photostudio.dto.ProfileResponse;
import ru.mirea.photostudio.service.CurrentUserService;
import ru.mirea.photostudio.service.UserAccountService;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {
    private final CurrentUserService currentUserService;
    private final UserAccountService userAccountService;

    /** Профиль текущего пользователя (любая роль). */
    @GetMapping("/me")
    public ProfileResponse me(@AuthenticationPrincipal Jwt jwt) {
        return currentUserService.getProfile(jwt);
    }

    /** Только ADMIN: учётная запись для существующего фотографа. */
    @PostMapping("/photographers")
    @ResponseStatus(HttpStatus.CREATED)
    public ProfileResponse createPhotographerAccount(@Valid @RequestBody CreatePhotographerAccountRequest request) {
        return userAccountService.createPhotographerAccount(request);
    }
}
