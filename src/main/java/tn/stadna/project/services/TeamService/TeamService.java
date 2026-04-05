package tn.stadna.project.services.TeamService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.Team;
import tn.stadna.project.repository.TeamRepository;

import java.util.List;

@Service
public class TeamService {

    private final TeamRepository repo;

    public TeamService(TeamRepository repo) {
        this.repo = repo;
    }

    public List<Team> getAll() {
        return repo.findAll();
    }

    public Team getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Team not found"));
    }

    public Team create(Team team) {

        if (repo.findByName(team.getName()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Team name already exists");
        }

        return repo.save(team);
    }

    public Team update(Long id, Team payload) {
        Team existing = getById(id);

        existing.setName(payload.getName());
        existing.setCaptainId(payload.getCaptainId());

        return repo.save(existing);
    }
    public List<Team> getTeamsByCaptain(Long captainId) {
        return repo.findByCaptainId(captainId);
    }
    public void delete(Long id) {
        repo.deleteById(id);
    }
}