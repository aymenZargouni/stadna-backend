package tn.stadna.project.controller.TeamMemberController;


import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.TeamMember;
import tn.stadna.project.services.TeamMemberService.TeamMemberService;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;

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
}