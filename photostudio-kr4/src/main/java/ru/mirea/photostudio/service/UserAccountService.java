package ru.mirea.photostudio.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.photostudio.dto.CreatePhotographerAccountRequest;
import ru.mirea.photostudio.dto.ProfileResponse;
import ru.mirea.photostudio.exception.BusinessRuleException;
import ru.mirea.photostudio.exception.ResourceNotFoundException;
import ru.mirea.photostudio.exception.UsernameAlreadyExistsException;
import ru.mirea.photostudio.model.Role;
import ru.mirea.photostudio.model.User;
import ru.mirea.photostudio.repository.PhotographerRepository;
import ru.mirea.photostudio.repository.UserRepository;

/** Учётные записи фотографов создаёт только администратор (публичной регистрации фотографов нет). */
@Service
@RequiredArgsConstructor
public class UserAccountService {
    private final UserRepository userRepository;
    private final PhotographerRepository photographerRepository;
    private final PasswordEncoder passwordEncoder;

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public ProfileResponse createPhotographerAccount(CreatePhotographerAccountRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UsernameAlreadyExistsException(request.getUsername());
        }
        Long photographerId = request.getPhotographerId();
        if (!photographerRepository.existsById(photographerId)) {
            throw new ResourceNotFoundException("Фотограф", photographerId);
        }
        if (userRepository.existsByPhotographerId(photographerId)) {
            throw new BusinessRuleException("У фотографа " + photographerId + " уже есть учётная запись");
        }
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(Role.PHOTOGRAPHER);
        user.setPhotographerId(photographerId);
        user = userRepository.save(user);
        return new ProfileResponse(user.getId(), user.getUsername(), user.getRole(), null, user.getPhotographerId());
    }
}
