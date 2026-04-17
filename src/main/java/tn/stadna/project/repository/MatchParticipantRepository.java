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

    // SOCIAL SIGNAL: Count participants who share a specific skill level
    @Query("SELECT COUNT(mp) FROM MatchParticipant mp JOIN UserProfile up ON mp.user.id = up.userId WHERE mp.match.id = :matchId AND up.skillLevel = :skillLevel")
    long countByMatchIdAndUserSkillLevel(Long matchId, tn.stadna.project.entities.Match.SkillLevel skillLevel);

    // Delete a participant (when user leaves)
    void deleteByMatchIdAndUserId(Long matchId, Long userId);
}
