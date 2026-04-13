package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.Match;

import java.time.LocalDateTime;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {

    List<Match> findByTournamentId(Long tournamentId);

    // Filter by status
    List<Match> findByStatus(Match.MatchStatus status);

    // Filter by match type
    List<Match> findByMatchType(Match.MatchType matchType);

    // Filter by date range
    @Query("SELECT m FROM Match m WHERE m.matchDate BETWEEN :startDate AND :endDate")
    List<Match> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Search by team name (home or away team) - requires join with teams table
    @Query("SELECT m FROM Match m JOIN Team ht ON m.homeTeamId = ht.id JOIN Team at ON m.awayTeamId = at.id " +
           "WHERE LOWER(ht.name) LIKE LOWER(CONCAT('%', :teamName, '%')) OR " +
           "LOWER(at.name) LIKE LOWER(CONCAT('%', :teamName, '%'))")
    List<Match> searchByTeamName(@Param("teamName") String teamName);

    // Search by team name with status filter
    @Query("SELECT m FROM Match m JOIN Team ht ON m.homeTeamId = ht.id JOIN Team at ON m.awayTeamId = at.id " +
           "WHERE (LOWER(ht.name) LIKE LOWER(CONCAT('%', :teamName, '%')) OR " +
           "LOWER(at.name) LIKE LOWER(CONCAT('%', :teamName, '%'))) AND " +
           "m.status = :status")
    List<Match> searchByTeamNameAndStatus(@Param("teamName") String teamName, @Param("status") Match.MatchStatus status);

    // Filter by spots availability (at least one team has spots)
    @Query("SELECT m FROM Match m WHERE " +
           "(COALESCE(m.maxPlayersPerTeam, 6) - COALESCE(m.homeTeamParticipants, 0)) > 0 OR " +
           "(COALESCE(m.maxPlayersPerTeam, 6) - COALESCE(m.awayTeamParticipants, 0)) > 0")
    List<Match> findMatchesWithAvailableSpots();

    // Filter by full matches (both teams are full)
    @Query("SELECT m FROM Match m WHERE " +
           "(COALESCE(m.maxPlayersPerTeam, 6) - COALESCE(m.homeTeamParticipants, 0)) <= 0 AND " +
           "(COALESCE(m.maxPlayersPerTeam, 6) - COALESCE(m.awayTeamParticipants, 0)) <= 0")
    List<Match> findMatchesFull();

    // Filter by tournament and status
    List<Match> findByTournamentIdAndStatus(Long tournamentId, Match.MatchStatus status);

    // Combined filter with all parameters
    @Query("SELECT m FROM Match m JOIN Team ht ON m.homeTeamId = ht.id JOIN Team at ON m.awayTeamId = at.id " +
           "WHERE (:teamName IS NULL OR LOWER(ht.name) LIKE LOWER(CONCAT('%', :teamName, '%')) OR " +
           "LOWER(at.name) LIKE LOWER(CONCAT('%', :teamName, '%'))) AND " +
           "(:status IS NULL OR m.status = :status) AND " +
           "(:tournamentId IS NULL OR m.tournament.id = :tournamentId) AND " +
           "(:startDate IS NULL OR m.matchDate >= :startDate) AND " +
           "(:endDate IS NULL OR m.matchDate <= :endDate)")
    List<Match> findWithFilters(
            @Param("teamName") String teamName,
            @Param("status") Match.MatchStatus status,
            @Param("tournamentId") Long tournamentId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}
