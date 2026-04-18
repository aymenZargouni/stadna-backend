package tn.stadna.project.services.TeamService;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.HashMap;
import java.util.Map;

/**
 * TeamMLService — Appelle Flask app.py pour prédire la force de l'équipe.
 *
 * Modèle : RandomForest ré-entraîné sur équipes avec 3–30 matchs (STADNA-calibré)
 * Classes : 0=Weak, 1=Medium, 2=Strong
 *
 * Features envoyées (ordre exact de app.py) :
 *   matches, wins, draws, losses, goals_for, goals_against, goal_diff
 */
@Service
public class TeamMLService {

    private static final String FLASK_URL = "http://localhost:5000/predict";
    private final RestTemplate restTemplate = new RestTemplate();

    public String predictStrength(int points, int position,
                                  int matchesPlayed, int wins,
                                  int goalDifference) {

        if (matchesPlayed == 0) return "No data";

        // Calcul des features dérivées depuis TeamRanking
        int draws  = Math.max(0, points - wins * 3);
        int losses = Math.max(0, matchesPlayed - wins - draws);

        double goalsForPerMatch     = (3.0 + (double) goalDifference / matchesPlayed) / 2.0;
        double goalsAgainstPerMatch = (3.0 - (double) goalDifference / matchesPlayed) / 2.0;

        int goalsFor     = Math.max(0, (int) Math.round(goalsForPerMatch * matchesPlayed));
        int goalsAgainst = Math.max(0, (int) Math.round(goalsAgainstPerMatch * matchesPlayed));
        int goalDiff     = goalsFor - goalsAgainst;

        Map<String, Object> payload = new HashMap<>();
        payload.put("matches",        matchesPlayed);
        payload.put("wins",           wins);
        payload.put("draws",          draws);
        payload.put("losses",         losses);
        payload.put("goals_for",      goalsFor);
        payload.put("goals_against",  goalsAgainst);
        payload.put("goal_diff",      goalDiff);

        System.out.println("[ML] Sending to Flask: " + payload);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(payload, headers);

            ResponseEntity<Map> response = restTemplate.postForEntity(
                    FLASK_URL, entity, Map.class);

            if (response.getBody() != null && response.getBody().containsKey("strength")) {
                String strength = (String) response.getBody().get("strength");
                System.out.println("[ML] Flask response: " + strength);
                return strength;
            }

        } catch (Exception e) {
            System.err.println("[ML] Flask unavailable: " + e.getMessage());
            return fallbackPredict(matchesPlayed, wins, draws, losses, goalDiff);
        }

        return "Unknown";
    }

    private String fallbackPredict(int matches, int wins, int draws,
                                   int losses, int goalDiff) {
        if (matches == 0) return "No data";
        double winRate  = (double) wins / matches;
        double gdPerM   = (double) goalDiff / matches;
        double lossRate = (double) losses / matches;

        if (winRate >= 0.55 && gdPerM >= 0.8)   return "Strong";
        if (winRate <= 0.25 || lossRate >= 0.55) return "Weak";
        return "Medium";
    }
}