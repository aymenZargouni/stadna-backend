package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.Tournament;

public interface TournamentRepository extends JpaRepository<Tournament, Long> {
}
