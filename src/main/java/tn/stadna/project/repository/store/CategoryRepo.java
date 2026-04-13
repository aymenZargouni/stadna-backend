package tn.stadna.project.repository.store;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.store.Category;

import java.util.Optional;

public interface CategoryRepo extends JpaRepository<Category, Long> {
    boolean existsByName(String name);

    Optional<Category> findByName(String name);
}