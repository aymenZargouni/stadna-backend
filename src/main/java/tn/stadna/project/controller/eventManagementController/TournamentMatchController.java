package tn.stadna.project.controller.eventManagementController;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.TournamentMatch;
import tn.stadna.project.services.eventServices.TournamentMatchService;

import java.util.Map;

@RestController
@RequestMapping("/api/tournament-matches")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TournamentMatchController {

    private final TournamentMatchService tournamentMatchService;

    @PutMapping("/{id}/score")
    public ResponseEntity<TournamentMatch> updateScore(
            @PathVariable Long id,
            @RequestBody Map<String, Integer> scores) {
        
        Integer homeScore = scores.get("homeScore");
        Integer awayScore = scores.get("awayScore");
        
        if (homeScore == null || awayScore == null) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(tournamentMatchService.updateScore(id, homeScore, awayScore));
    }
}
