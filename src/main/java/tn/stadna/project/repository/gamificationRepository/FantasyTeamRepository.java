package tn.stadna.project.repository.gamificationRepository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.gamificationEntities.FantasyTeam;

import java.util.List;
import java.util.Optional;

@Repository
public interface FantasyTeamRepository extends JpaRepository<FantasyTeam, Long> {

    // Check if user already joined this fantasy game
    boolean existsByFantasyGameIdAndUserId(Long fantasyGameId, Long userId);

    // Get a user's fantasy team in a specific game
    Optional<FantasyTeam> findByFantasyGameIdAndUserId(Long fantasyGameId, Long userId);

    // Get all fantasy teams in a game (for leaderboard)
    List<FantasyTeam> findByFantasyGameId(Long fantasyGameId);
}
