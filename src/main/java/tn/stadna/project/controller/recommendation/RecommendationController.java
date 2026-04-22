package tn.stadna.project.controller.recommendation;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.Match;
import tn.stadna.project.services.recommendation.RecommendationService;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    @GetMapping("/matches")
    public ResponseEntity<List<Match>> getRecommendedMatches(@RequestParam Long userId) {
        List<Match> recommendations = recommendationService.getRecommendedMatches(userId);
        return ResponseEntity.ok(recommendations);
    }
}
