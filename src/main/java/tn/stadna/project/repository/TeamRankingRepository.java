package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.TeamRanking;

import java.util.List;
import java.util.Optional;

public interface TeamRankingRepository extends JpaRepository<TeamRanking, Long> {

    List<TeamRanking> findBySeason(Integer season);

    boolean existsByTeamIdAndSeason(Long teamId, Integer season);

    List<TeamRanking> findBySeasonOrderByPointsDesc(Integer season); // classement


    Optional<TeamRanking> findByTeamIdAndSeason(Long teamId, Integer season);

    List<TeamRanking> findAllByOrderByPointsDesc();
    List<TeamRanking> findByTeamId(Long teamId);

}