package tn.stadna.project.controller.TeamMemberController;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.TeamMember;
import tn.stadna.project.services.TeamMemberService.TeamMemberService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/team-members")
public class TeamMemberController {

    private final TeamMemberService service;

    public TeamMemberController(TeamMemberService service) {
        this.service = service;
    }

    @GetMapping
    public List<TeamMember> getAll() { return service.getAll(); }

    @GetMapping("/{id}")
    public TeamMember getById(@PathVariable Long id) { return service.getById(id); }

    @GetMapping("/team/{teamId}")
    public List<TeamMember> getByTeam(@PathVariable Long teamId) {
        return service.getByTeamId(teamId);
    }
    
    @PostMapping
    public ResponseEntity<TeamMember> create(@RequestBody TeamMember tm) {
        if (tm.getTeamId() == null)
            return ResponseEntity.badRequest().build();
        if (tm.getUserId() == null)
            return ResponseEntity.badRequest().build();
        if (tm.getPosition() == null)
            return ResponseEntity.badRequest().build();
        if (tm.getIsActive() == null) tm.setIsActive(true);
        tm.setPrice(5.0);

        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(tm));
    }


    @PostMapping("/admin")
    public ResponseEntity<?> createAdmin(@RequestBody Map<String, Object> payload) {
        try {
            Long   teamId   = ((Number) payload.get("teamId")).longValue();
            Long   userId   = ((Number) payload.get("userId")).longValue();
            String posStr   = (String) payload.get("position");
            String isActive = payload.getOrDefault("isActive", "true").toString();

            tn.stadna.project.entities.Position position;
            try {
                position = tn.stadna.project.entities.Position.valueOf(posStr.toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Invalid position: " + posStr
                                + ". Valid values: GK, CB, CM, FW"));
            }

            TeamMember tm = new TeamMember();
            tm.setTeamId(teamId);
            tm.setUserId(userId);
            tm.setPosition(position);
            tm.setIsActive(Boolean.parseBoolean(isActive));
            tm.setPrice(5.0);

            return ResponseEntity.status(HttpStatus.CREATED).body(service.create(tm));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<TeamMember> update(@PathVariable Long id,
                                             @RequestBody TeamMember tm) {
        return ResponseEntity.ok(service.update(id, tm));
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) { service.delete(id); }


    @PostMapping("/join")
    public TeamMember requestJoin(@RequestBody TeamMember tm) {
        return service.requestJoin(tm);
    }

    @PutMapping("/accept/{id}")
    public TeamMember accept(@PathVariable Long id) { return service.accept(id); }

    @DeleteMapping("/reject/{id}")
    public void reject(@PathVariable Long id) { service.reject(id); }

    @GetMapping("/pending/{teamId}")
    public List<TeamMember> getPending(@PathVariable Long teamId) {
        return service.getPending(teamId);
    }

    @GetMapping("/my-status/{userId}")
    public ResponseEntity<Map<String, Object>> getMyStatus(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getMyStatus(userId));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationErrors(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest()
                .body(ex.getBindingResult().getAllErrors());
    }
}