package tn.stadna.project.services.recommendation;

import lombok.RequiredArgsConstructor;
import ai.onnxruntime.*;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.CasualMatch;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.MatchLocation;
import tn.stadna.project.entities.SkillLevel;
import tn.stadna.project.entities.UserProfile;
import tn.stadna.project.repository.CasualMatchRepository;
import tn.stadna.project.repository.MatchLocationRepository;
import tn.stadna.project.repository.MatchParticipantRepository;
import tn.stadna.project.repository.UserProfileRepository;
import tn.stadna.project.services.MatchProbabilityClient;

import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final CasualMatchRepository casualMatchRepository;
    private final MatchLocationRepository locationRepository;
    private final UserProfileRepository userProfileRepository;
    private final MatchParticipantRepository matchParticipantRepository;
    private final MatchProbabilityClient probabilityClient;

    private OrtEnvironment env;
    private OrtSession session;

    @PostConstruct
    public void init() {
        try {
            this.env = OrtEnvironment.getEnvironment();
            // Load model from resources
            InputStream modelStream = getClass().getResourceAsStream("/ai/match_recommender.onnx");
            if (modelStream == null) {
                System.err.println("[AI ERROR] Model file not found in resources!");
                return;
            }
            byte[] modelArray = modelStream.readAllBytes();
            this.session = env.createSession(modelArray);
            System.out.println("[AI SUCCESS] ONNX Recommendation Model loaded perfectly!");
        } catch (Exception e) {
            System.err.println("[AI ERROR] Failed to load ONNX model: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Ranks matches for a specific user based on proximity and skill match.
     */
    public List<Match> getRecommendedMatches(Long userId) {
        System.out.println("[AI DEBUG] Fetching recommendations for user: " + userId);
        UserProfile profile = userProfileRepository.findById(userId).orElse(null);
        if (profile == null) {
            System.err.println("[AI WARN] No profile found for user " + userId + ". Recommendations will be neutral (0.0).");
        }
        
        List<CasualMatch> casualMatches = casualMatchRepository.findAll();
        System.out.println("[AI DEBUG] Found " + casualMatches.size() + " casual matches in database.");

        return casualMatches.stream()
                .map(m -> (Match) m)
                .filter(m -> m.getStatus() == Match.MatchStatus.SCHEDULED)
                .peek(m -> {
                    // Enrich team names
                    m.setHomeTeamName(m.getHomeTeamName() != null ? m.getHomeTeamName() : "Home Team");
                    m.setAwayTeamName(m.getAwayTeamName() != null ? m.getAwayTeamName() : "Away Team");

                    // Enrich with location for Map
                    MatchLocation geom = locationRepository.findByMatchId(m.getId()).orElse(null);
                    if (geom != null && geom.getLatitude() != null && geom.getLongitude() != null) {
                        m.setLatitude(geom.getLatitude().doubleValue());
                        m.setLongitude(geom.getLongitude().doubleValue());
                    }

                    // Enrich with probabilities for UI
                    MatchProbabilityClient.MLProbabilityResponse response = probabilityClient.getProbability(m);
                    m.setOccurrenceProbability(response.getProbability());
                    m.setSafetyWarning(response.getVerdict());

                    // Calculate AI Score only if profile exists
                    if (profile != null) {
                        double score = calculateAiScore(profile, m);
                        m.setAiScore(score);
                        m.setRecommendedByAi(score >= 0.60);
                    } else {
                        m.setAiScore(0.0);
                        m.setRecommendedByAi(false);
                    }
                })
                .sorted((m1, m2) -> Double.compare(m2.getAiScore(), m1.getAiScore()))
                .collect(Collectors.toList());
    }

    private double calculateAiScore(UserProfile user, Match match) {
        if (session == null) {
            System.err.println("[AI ERROR] ONNX Session is NULL. AI scoring disabled.");
            return 0.5;
        }
        
        if (user.getLatitude() == null || user.getLongitude() == null) {
            System.err.println("[AI WARN] User coordinates missing for user " + user.getUserId());
            return 0.5;
        }

        try {
            MatchLocation location = locationRepository.findByMatchId(match.getId()).orElse(null);
            if (location == null) {
                System.out.println("[AI DEBUG] No location found for match " + match.getId());
                return 0.5;
            }

            // 1. Raw Feature Extraction
            float userLat = user.getLatitude().floatValue();
            float userLon = user.getLongitude().floatValue();
            float matchLat = location.getLatitude().floatValue();
            float matchLon = location.getLongitude().floatValue();
            
            if (matchLat == 0.0f && matchLon == 0.0f) {
                System.err.println("[AI WARN] Match " + match.getId() + " has 0.0 coordinates. Recommendation will be neutral.");
                return 0.5;
            }
            
            float userSkill = (float) getSkillId(user.getSkillLevel());
            float matchSkill = 0f;
            
            // CRITICAL: Handle Hibernate proxies to get the actual CasualMatch fields
            if (match instanceof CasualMatch) {
                matchSkill = (float) getSkillId(((CasualMatch) match).getSkillLevel());
            } else {
                // Manual check if we can find the skill in the DB if it's a proxy
                try {
                    matchSkill = (float) getSkillId(casualMatchRepository.findById(match.getId())
                            .map(CasualMatch::getSkillLevel)
                            .orElse(SkillLevel.ANY));
                } catch (Exception e) {
                    System.err.println("[AI ERROR] Could not extract skill for match " + match.getId());
                }
            }

            float similarCount = 0f;
            if (user.getSkillLevel() != null) {
                similarCount = (float) matchParticipantRepository.countByMatchIdAndUserSkillLevel(match.getId(), user.getSkillLevel());
            }
            float maxPlayers = (float) (match.getMaxPlayersPerTeam() != null ? match.getMaxPlayersPerTeam() : 12);

            float[][] inputData = {{ 
                userLat, userLon, matchLat, matchLon, 
                userSkill, matchSkill, similarCount, maxPlayers 
            }};
            
            // DEBUG VECTOR
            System.out.println(String.format("[AI VECTOR] Match %d -> [%.4f, %.4f, %.4f, %.4f, %.1f, %.1f, %.1f, %.1f]", 
                match.getId(), userLat, userLon, matchLat, matchLon, userSkill, matchSkill, similarCount, maxPlayers));

            // 2. Prepare ONNX Input
            OnnxTensor tensor = OnnxTensor.createTensor(env, inputData);
            Map<String, OnnxTensor> inputs = Map.of("float_input", tensor);
            
            // 3. Inference
            try (OrtSession.Result results = session.run(inputs)) {
                double score;
                if (results.size() >= 2) {
                    List<OnnxMap> resultsList = (List<OnnxMap>) results.get(1).getValue();
                    OnnxMap probabilitiesMap = resultsList.get(0);
                    Map<Long, Float> probabilities = (Map<Long, Float>) probabilitiesMap.getValue();
                    score = probabilities.get(1L).doubleValue();
                } else {
                    float[][] output = (float[][]) results.get(0).getValue();
                    score = (double) output[0][0];
                }

                // 4. POSITIONAL SCARCITY BOOST (Rule-based augmentation)
                if (user.getPreferredPosition() != null) {
                    long samePosCount = matchParticipantRepository.countByMatchIdAndUserPosition(match.getId(), user.getPreferredPosition());
                    
                    if (samePosCount == 0) {
                        score += 0.20; // High Boost: Team desperately needs this position
                        System.out.println("[AI BOOST] Position Scarcity +0.20 for match " + match.getId());
                    } else if (samePosCount == 1) {
                        score += 0.05; // Minor Boost: Team has one, but backup is good
                        System.out.println("[AI BOOST] Position Scarcity +0.05 for match " + match.getId());
                    }
                }

                double finalScore = Math.min(1.0, score);
                System.out.println("[AI SCORE] Match " + match.getId() + " final score: " + finalScore);
                return finalScore;
            }
        } catch (Exception e) {
            System.err.println("[AI ERROR] Inference failed for match " + match.getId() + ": " + e.getMessage());
            e.printStackTrace();
            return 0.5;
        }
    }

    private int getSkillId(SkillLevel skill) {
        if (skill == null) return 0;
        return switch (skill) {
            case ANY -> 0;
            case BEGINNER -> 1;
            case INTERMEDIATE -> 2;
            case ADVANCED -> 3;
        };
    }
}
