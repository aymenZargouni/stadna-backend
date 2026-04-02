package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.sponsor;

import java.util.Optional;

public interface SponsorRepository extends JpaRepository<sponsor, Long> {

    Optional<sponsor> findByContactEmail(String contactEmail);

    Optional<sponsor> findByPhone(String phone);
}