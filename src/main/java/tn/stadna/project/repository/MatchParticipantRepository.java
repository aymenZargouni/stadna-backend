package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.MatchParticipant;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchParticipantRepository extends JpaRepository<MatchParticipant, Long> {

    // Find all participants for a specific match
    List<MatchParticipant> findByMatchId(Long matchId);

    // Find all matches a user has joined
    List<MatchParticipant> findByUserId(Long userId);

    // Find specific participant by match and user (returns empty if not joined)
    Optional<MatchParticipant> findByMatchIdAndUserId(Long matchId, Long userId);

    // Check if user has joined a match
    boolean existsByMatchIdAndUserId(Long matchId, Long userId);

    // Count participants for a team in a match
    @Query("SELECT COUNT(mp) FROM MatchParticipant mp WHERE mp.match.id = :matchId AND mp.teamId = :teamId")
    long countByMatchIdAndTeamId(Long matchId, Long teamId);

    // Delete a participant (when user leaves)
    void deleteByMatchIdAndUserId(Long matchId, Long userId);
   // List<MatchParticipant> findByUser_IdOrderByIdDesc(Long userId);
    List<MatchParticipant> findByMatch_IdAndTeamId(Long matchId, Long teamId);
    List<MatchParticipant> findByTeamIdOrderByIdDesc(Long teamId);//team
    List<MatchParticipant> findByUserIdOrderByIdDesc(Long userId);//team

}
