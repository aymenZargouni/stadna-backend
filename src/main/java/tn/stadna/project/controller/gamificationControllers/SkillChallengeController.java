package tn.stadna.project.controller.gamificationControllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.dto.AttemptRequestDTO;
import tn.stadna.project.dto.ChallengeAttemptDTO;
import tn.stadna.project.dto.SkillChallengeDTO;
import tn.stadna.project.services.gamificationServices.SkillChallengeService;

import java.util.List;

@RestController
@RequestMapping("/api/challenges")
@CrossOrigin(origins = "*")
public class SkillChallengeController {

    private final SkillChallengeService service;

    @Autowired
    public SkillChallengeController(SkillChallengeService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<SkillChallengeDTO>> getAllChallenges() {
        return ResponseEntity.ok(service.getAllChallenges());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SkillChallengeDTO> getChallengeById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getChallengeById(id));
    }

    @PostMapping
    public ResponseEntity<SkillChallengeDTO> createChallenge(@RequestBody SkillChallengeDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createChallenge(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SkillChallengeDTO> updateChallenge(@PathVariable Long id,
                                                              @RequestBody SkillChallengeDTO dto) {
        return ResponseEntity.ok(service.updateChallenge(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteChallenge(@PathVariable Long id) {
        service.deleteChallenge(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/attempt")
    public ResponseEntity<ChallengeAttemptDTO> submitAttempt(@PathVariable Long id,
                                                              @RequestBody AttemptRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.saveAttempt(id, request));
    }

    @GetMapping("/{id}/leaderboard")
    public ResponseEntity<List<ChallengeAttemptDTO>> getLeaderboard(@PathVariable Long id) {
        return ResponseEntity.ok(service.getTopScores(id));
    }

    @GetMapping("/{id}/my-attempts")
    public ResponseEntity<List<ChallengeAttemptDTO>> getUserAttempts(@PathVariable Long id,
                                                                      @RequestParam Long userId) {
        return ResponseEntity.ok(service.getUserAttempts(id, userId));
    }
}
