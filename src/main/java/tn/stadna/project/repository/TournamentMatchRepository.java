package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.stadna.project.entities.TournamentMatch;
import tn.stadna.project.entities.Match;

import java.time.LocalDateTime;
import java.util.List;

public interface TournamentMatchRepository extends JpaRepository<TournamentMatch, Long> {

    List<TournamentMatch> findByTournamentId(Long tournamentId);

    List<TournamentMatch> findByTournamentIdAndStatus(Long tournamentId, Match.MatchStatus status);

    @Query("SELECT tm FROM TournamentMatch tm JOIN Team ht ON tm.homeTeamId = ht.id JOIN Team at ON tm.awayTeamId = at.id " +
           "WHERE LOWER(ht.name) LIKE LOWER(CONCAT('%', :teamName, '%')) OR " +
           "LOWER(at.name) LIKE LOWER(CONCAT('%', :teamName, '%'))")
    List<TournamentMatch> searchByTeamName(@Param("teamName") String teamName);

    @Query("SELECT tm FROM TournamentMatch tm JOIN Team ht ON tm.homeTeamId = ht.id JOIN Team at ON tm.awayTeamId = at.id " +
           "WHERE (:teamName IS NULL OR LOWER(ht.name) LIKE LOWER(CONCAT('%', :teamName, '%')) OR " +
           "LOWER(at.name) LIKE LOWER(CONCAT('%', :teamName, '%'))) AND " +
           "(:status IS NULL OR tm.status = :status) AND " +
           "(:tournamentId IS NULL OR tm.tournament.id = :tournamentId) AND " +
           "(:startDate IS NULL OR tm.matchDate >= :startDate) AND " +
           "(:endDate IS NULL OR tm.matchDate <= :endDate)")
    List<TournamentMatch> findWithFilters(
            @Param("teamName") String teamName,
            @Param("status") Match.MatchStatus status,
            @Param("tournamentId") Long tournamentId,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);
}
