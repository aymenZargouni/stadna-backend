package tn.stadna.project.repository.gamificationRepository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.gamificationEntities.FantasyGame;
import tn.stadna.project.entities.gamificationEntities.FantasyGame.FantasyGameStatus;

import java.util.List;
import java.util.Optional;

@Repository
public interface FantasyGameRepository extends JpaRepository<FantasyGame, Long> {

    // Check if a fantasy game already exists for a given tournament
    boolean existsByTournamentId(Long tournamentId);

    // Find fantasy game by tournament
    Optional<FantasyGame> findByTournamentId(Long tournamentId);

    // Find all fantasy games by status
    List<FantasyGame> findByStatus(FantasyGameStatus status);
}
