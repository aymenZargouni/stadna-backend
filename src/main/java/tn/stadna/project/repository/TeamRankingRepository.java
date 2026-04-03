package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.stadna.project.entities.TeamRanking;

import java.util.List;

public interface TeamRankingRepository extends JpaRepository<TeamRanking, Long> {

    List<TeamRanking> findBySeason(Integer season);

    boolean existsByTeamIdAndSeason(Long teamId, Integer season);

    List<TeamRanking> findBySeasonOrderByPointsDesc(Integer season); // classement
}