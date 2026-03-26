package tn.stadna.project.services.userServices;


import org.springframework.stereotype.Service;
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
            throw new RuntimeException("Ranking already exists for this team in this season");
        }

        return repo.save(ranking);
    }

    public List<TeamRanking> getAll() {
        return repo.findAll();
    }

    public TeamRanking getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Ranking not found"));
    }

    public TeamRanking update(Long id, TeamRanking data) {
        TeamRanking existing = getById(id);

        existing.setPoints(data.getPoints());
        existing.setPosition(data.getPosition());
        existing.setSeason(data.getSeason());
        existing.setTeamId(data.getTeamId());

        return repo.save(existing);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }

    public List<TeamRanking> getBySeason(Integer season) {
        return repo.findBySeason(season);
    }
}