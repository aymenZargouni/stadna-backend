package tn.stadna.project.controller.TeamController;
import org.springframework.security.core.Authentication;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.services.TeamService.TeamService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.Team;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/teams")
public class TeamController {

    private final TeamService service;
    private final UserRepository userRepository;

    public TeamController(TeamService service, UserRepository userRepository) {
        this.service = service;
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<Team> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public Team getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PostMapping
    public Team create(@Valid @RequestBody Team team) {
        return service.create(team);
    }


    @GetMapping("/my-teams/{userId}")
    public List<Team> getMyTeams(@PathVariable Long userId) {
        return service.getTeamsByCaptain(userId);
    }

    @PutMapping("/{id}")
    public Team update(@PathVariable Long id, @Valid @RequestBody Team team) {
        return service.update(id, team);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}