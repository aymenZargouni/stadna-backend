package tn.stadna.project.controller.recommendation;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.UserMatchInteraction.MatchAction;
import tn.stadna.project.services.recommendation.InteractionService;

import java.util.Map;

@RestController
@RequestMapping("/api/interactions")
@RequiredArgsConstructor
public class InteractionController {

    private final InteractionService interactionService;

    @PostMapping("/log")
    public ResponseEntity<Void> logInteraction(@RequestBody Map<String, Object> payload) {
        Long userId = Long.valueOf(payload.get("userId").toString());
        Long matchId = Long.valueOf(payload.get("matchId").toString());
        MatchAction action = MatchAction.valueOf(payload.get("action").toString());

        interactionService.logInteraction(userId, matchId, action);
        return ResponseEntity.ok().build();
    }
}
