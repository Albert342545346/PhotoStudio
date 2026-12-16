package ru.mirea.photostudio.repository;

import ru.mirea.photostudio.model.Photographer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PhotographerRepository extends JpaRepository<Photographer, Long>, JpaSpecificationExecutor<Photographer> {
    boolean existsByPhone(String phone);

    boolean existsByPhoneAndIdNot(String phone, Long id);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);
}
