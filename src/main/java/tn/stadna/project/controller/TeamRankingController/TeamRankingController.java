package tn.stadna.project.controller.TeamRankingController;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.TeamRanking;
import tn.stadna.project.services.TeamRankingService.TeamRankingService;

import java.util.List;

@RestController
@RequestMapping("/api/team-rankings")
public class TeamRankingController {

    private final TeamRankingService service;

    public TeamRankingController(TeamRankingService service) {
        this.service = service;
    }

    @PostMapping
    public TeamRanking create(@Valid @RequestBody TeamRanking ranking) {
        return service.create(ranking);
    }

    @GetMapping
    public List<TeamRanking> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public TeamRanking getById(@PathVariable Long id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public TeamRanking update(@PathVariable Long id,
                              @RequestBody TeamRanking ranking) {
        return service.update(id, ranking);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping("/season/{season}")
    public List<TeamRanking> getBySeason(@PathVariable Integer season) {
        return service.getBySeason(season);
    }

    //  classement
    @GetMapping("/table/{season}")
    public List<TeamRanking> getRankingTable(@PathVariable Integer season) {
        return service.getRankingTable(season);
    }
}