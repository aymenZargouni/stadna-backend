package tn.stadna.project.controller.TeamController;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.services.TeamService.TeamExternalService;

import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin(origins = "http://localhost:4200")

public class TeamExternalController {

    private final TeamExternalService service;

    public TeamExternalController(TeamExternalService service) {
        this.service = service;
    }

    @GetMapping("/api/teams/{id}/logo")
    public ResponseEntity<Map<String, Object>> getLogo(@PathVariable Long id) {
        return ResponseEntity.ok(service.getTeamLogo(id));
    }

    @GetMapping("/api/teams/{id}/motivation")
    public ResponseEntity<Map<String, Object>> getMotivation(@PathVariable Long id) {
        return ResponseEntity.ok(service.getTeamMotivation(id));
    }

    @GetMapping("/api/teams/{id}/generate-description")
    public ResponseEntity<Map<String, Object>> generateDescription(@PathVariable Long id) {
        return ResponseEntity.ok(service.generateTeamDescription(id));
    }

    @GetMapping("/api/teams/{id}/avatar-members")
    public ResponseEntity<List<Map<String, Object>>> getAvatarMembers(@PathVariable Long id) {
        return ResponseEntity.ok(service.getMemberAvatars(id));
    }

    @GetMapping("/api/teams/{id}/weather")
    public ResponseEntity<Map<String, Object>> getWeather(@PathVariable Long id) {
        return ResponseEntity.ok(service.getTeamWeather(id));
    }
}