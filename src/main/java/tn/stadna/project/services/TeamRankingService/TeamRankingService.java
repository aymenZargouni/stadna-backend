package tn.stadna.project.services.TeamRankingService;


import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.TeamRanking;
import tn.stadna.project.repository.TeamRankingRepository;

import java.util.List;

@Service
public class TeamRankingService {

    private final TeamRankingRepository repo;

    public TeamRankingService(TeamRankingRepository repo) {
        this.repo = repo;
    }

    public TeamRanking create(TeamRanking ranking) {

        if (repo.existsByTeamIdAndSeason(ranking.getTeamId(), ranking.getSeason())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ranking already exists for this team in this season"
            );
        }

        try {
            return repo.save(ranking);
        } catch (DataIntegrityViolationException ex) {


            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Duplicate ranking (team + season already exists)"
            );
        }
    }

    public List<TeamRanking> getAll() {
        return repo.findAll();
    }

    public TeamRanking getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ranking not found"));
    }

    public TeamRanking update(Long id, TeamRanking data) {
        TeamRanking existing = getById(id);

        if (data.getPoints() != null)
            existing.setPoints(data.getPoints());

        if (data.getPosition() != null)
            existing.setPosition(data.getPosition());

        if (data.getSeason() != null)
            existing.setSeason(data.getSeason());

        if (data.getTeamId() != null)
            existing.setTeamId(data.getTeamId());

        if (data.getMatchesPlayed() != null)
            existing.setMatchesPlayed(data.getMatchesPlayed());

        if (data.getWins() != null)
            existing.setWins(data.getWins());

        if (data.getGoalDifference() != null)
            existing.setGoalDifference(data.getGoalDifference());

        return repo.save(existing);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    public List<TeamRanking> getBySeason(Integer season) {
        return repo.findBySeason(season);
    }

    public List<TeamRanking> getRankingTable(Integer season) {
        return repo.findBySeasonOrderByPointsDesc(season);
    }
}