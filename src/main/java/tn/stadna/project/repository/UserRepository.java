package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);
}

