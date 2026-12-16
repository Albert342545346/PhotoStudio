package ru.mirea.photostudio.repository;

import ru.mirea.photostudio.model.Hall;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface HallRepository extends JpaRepository<Hall, Long>, JpaSpecificationExecutor<Hall> {
    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);
}
