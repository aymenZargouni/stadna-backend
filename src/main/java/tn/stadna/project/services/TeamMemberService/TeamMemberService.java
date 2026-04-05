package tn.stadna.project.services.TeamMemberService;


import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.TeamMember;
import tn.stadna.project.repository.TeamMemberRepository;

import java.util.List;

@Service
public class TeamMemberService {

    private final TeamMemberRepository repo;

    public TeamMemberService(TeamMemberRepository repo) {
        this.repo = repo;
    }

    public List<TeamMember> getAll() {
        return repo.findAll();
    }

    public TeamMember getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "TeamMember not found"));
    }
    public List<TeamMember> getByTeamId(Long teamId) {
        return repo.findAllByTeamId(teamId);
    }
    public TeamMember create(TeamMember tm) {

        if (repo.findByTeamIdAndUserId(tm.getTeamId(), tm.getUserId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "User already in this team");
        }

        return repo.save(tm);
    }

    public TeamMember update(Long id, TeamMember payload) {
        TeamMember existing = getById(id);

        if (payload.getPosition() != null) {
            existing.setPosition(payload.getPosition());
        }

        if (payload.getIsActive() != null) {
            existing.setIsActive(payload.getIsActive());
        }

        if (payload.getPrice() != null) {
            existing.setPrice(payload.getPrice());
        }

        return repo.save(existing);
    }

    public void delete(Long id) {
        repo.deleteById(id);
    }
}