package tn.stadna.project.controller.TeamMemberController;


import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.TeamMember;

import org.springframework.web.bind.MethodArgumentNotValidException;
import tn.stadna.project.services.TeamMemberService.TeamMemberService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/team-members")
public class TeamMemberController {

    private final TeamMemberService service;

    public TeamMemberController(TeamMemberService service) {
        this.service = service;
    }

    @GetMapping
    public List<TeamMember> getAll() {
        return service.getAll();
    }

    @GetMapping("/{id}")
    public TeamMember getById(@PathVariable Long id) {
        return service.getById(id);
    }
    @GetMapping("/team/{teamId}")
    public List<TeamMember> getByTeam(@PathVariable Long teamId) {
        return service.getByTeamId(teamId);
    }
    @PostMapping
    public TeamMember create(@Valid @RequestBody TeamMember tm) {
        return service.create(tm);
    }

    @PutMapping("/{id}")
    public TeamMember update(@PathVariable Long id,
                             @Valid @RequestBody TeamMember tm) {
        return service.update(id, tm);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidationErrors(MethodArgumentNotValidException ex) {
        return ResponseEntity.badRequest().body(ex.getBindingResult().getAllErrors());
    }
    @PostMapping("/join")
    public TeamMember requestJoin(@RequestBody TeamMember tm) {
        return service.requestJoin(tm);
    }

    @PutMapping("/accept/{id}")
    public TeamMember accept(@PathVariable Long id) {
        return service.accept(id);
    }

    @DeleteMapping("/reject/{id}")
    public void reject(@PathVariable Long id) {
        service.reject(id);
    }

    @GetMapping("/pending/{teamId}")
    public List<TeamMember> getPending(@PathVariable Long teamId) {
        return service.getPending(teamId);
    }
    @GetMapping("/my-status/{userId}")
    public ResponseEntity<Map<String, Object>> getMyStatus(@PathVariable Long userId) {
        return ResponseEntity.ok(service.getMyStatus(userId));
    }
}