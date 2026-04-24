package tn.stadna.project.controller.gamificationControllers;



import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.dto.FantasyTeamDTO;
import tn.stadna.project.services.gamificationServices.FantasyTeamService;

import java.util.List;

@RestController
@RequestMapping("/api/fantasy-team")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class FantasyTeamController {

    private final FantasyTeamService fantasyTeamService;

    // User joins a fantasy game
    // POST /api/fantasy-team/join?fantasyGameId=1&userId=1
    @PostMapping("/join")
    public ResponseEntity<FantasyTeamDTO> joinGame(@RequestParam Long fantasyGameId,
                                                   @RequestParam Long userId,
                                                   @RequestParam String teamName) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(fantasyTeamService.joinGame(fantasyGameId, userId, teamName));
    }
    @GetMapping
    public ResponseEntity<List<FantasyTeamDTO>> getAllFantasyTeams() {
        return ResponseEntity.ok(fantasyTeamService.getAllFantasyTeams());
    }

    @GetMapping("/{id}")
    public ResponseEntity<FantasyTeamDTO> getFantasyTeamById(@PathVariable Long id) {
        return ResponseEntity.ok(fantasyTeamService.getFantasyTeamById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FantasyTeamDTO> updateFantasyTeam(@PathVariable Long id,
                                                            @RequestBody FantasyTeamDTO dto) {
        return ResponseEntity.ok(fantasyTeamService.updateFantasyTeam(id, dto));
    }

    @GetMapping("/by-game/{fantasyGameId}")
    public ResponseEntity<List<FantasyTeamDTO>> getLeaderboard(@PathVariable Long fantasyGameId) {
        return ResponseEntity.ok(fantasyTeamService.getLeaderboard(fantasyGameId));
    }

    // User leaves a fantasy game
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> leaveGame(@PathVariable Long id) {
        fantasyTeamService.leaveGame(id);
        return ResponseEntity.noContent().build();
    }
}
