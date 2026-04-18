package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.TournamentMatchInfo;

import java.util.List;
import java.util.Optional;

@Repository
public interface TournamentMatchInfoRepository extends JpaRepository<TournamentMatchInfo, Long> {

    Optional<TournamentMatchInfo> findByMatchId(Long matchId);

    List<TournamentMatchInfo> findByTournamentId(Long tournamentId);

    List<TournamentMatchInfo> findByTournamentIdAndRound(Long tournamentId, Integer round);

    List<TournamentMatchInfo> findByNextMatchId(Long nextMatchId);

    Optional<TournamentMatchInfo> findByTournamentIdAndIsFinalTrue(Long tournamentId);
}
