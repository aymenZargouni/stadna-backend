package tn.stadna.project.controller.eventManagementController;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.Match;
import tn.stadna.project.services.eventServices.MatchService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;

    @GetMapping
    public ResponseEntity<List<Match>> getAll() {
        return ResponseEntity.ok(matchService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Match> getById(@PathVariable Long id) {
        return ResponseEntity.ok(matchService.getById(id));
    }

    @GetMapping("/tournament/{tournamentId}")
    public ResponseEntity<List<Match>> getByTournament(@PathVariable Long tournamentId) {
        return ResponseEntity.ok(matchService.getByTournament(tournamentId));
    }

    @PostMapping
    public ResponseEntity<Match> create(@RequestBody Match match) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.create(match));
    }

    @PostMapping("/tournament/{tournamentId}")
    public ResponseEntity<Match> createForTournament(@PathVariable Long tournamentId, @RequestBody Match match) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.create(match, tournamentId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Match> update(@PathVariable Long id, @RequestBody Match match) {
        return ResponseEntity.ok(matchService.update(id, match));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        matchService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/join")
    public ResponseEntity<Match> joinMatch(@PathVariable Long id, @RequestBody Map<String, Long> request) {
        System.out.println("Received join request for match ID: " + id);
        System.out.println("Request body: " + request);
        
        Long userId = request.get("userId");
        System.out.println("Extracted userId from request: " + userId);
        
        Match updatedMatch = matchService.joinMatch(id, userId);
        System.out.println("Updated match user ID: " + (updatedMatch.getUser() != null ? updatedMatch.getUser().getId() : "null"));
        
        return ResponseEntity.ok(updatedMatch);
    }

    @PostMapping("/{id}/leave")
    public ResponseEntity<Match> leaveMatch(@PathVariable Long id) {
        Match updatedMatch = matchService.leaveMatch(id);
        return ResponseEntity.ok(updatedMatch);
    }
}