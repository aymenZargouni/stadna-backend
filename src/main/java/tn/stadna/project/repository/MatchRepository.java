package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.Match;

import java.time.LocalDateTime;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {

    // Filter by status
    List<Match> findByStatus(Match.MatchStatus status);

    // Filter by date range
    @Query("SELECT m FROM Match m WHERE m.matchDate BETWEEN :startDate AND :endDate")
    List<Match> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Filter by spots availability (common fields)
    @Query("SELECT m FROM Match m WHERE " +
           "(COALESCE(m.maxPlayersPerTeam, 6) - COALESCE(m.homeTeamParticipants, 0)) > 0 OR " +
           "(COALESCE(m.maxPlayersPerTeam, 6) - COALESCE(m.awayTeamParticipants, 0)) > 0")
    List<Match> findMatchesWithAvailableSpots();

    // Filter by full matches
    @Query("SELECT m FROM Match m WHERE " +
           "(COALESCE(m.maxPlayersPerTeam, 6) - COALESCE(m.homeTeamParticipants, 0)) <= 0 AND " +
           "(COALESCE(m.maxPlayersPerTeam, 6) - COALESCE(m.awayTeamParticipants, 0)) <= 0")
    List<Match> findMatchesFull();
}

