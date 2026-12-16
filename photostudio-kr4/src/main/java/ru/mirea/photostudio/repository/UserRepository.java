package ru.mirea.photostudio.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.mirea.photostudio.model.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByClientId(Long clientId);

    boolean existsByPhotographerId(Long photographerId);
}
