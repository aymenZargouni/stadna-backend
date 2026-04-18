package tn.stadna.project.services.recommendation;

import lombok.RequiredArgsConstructor;
import ai.onnxruntime.*;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.MatchLocation;
import tn.stadna.project.entities.UserProfile;
import tn.stadna.project.repository.MatchLocationRepository;
import tn.stadna.project.repository.MatchParticipantRepository;
import tn.stadna.project.repository.MatchRepository;
import tn.stadna.project.repository.UserProfileRepository;
import tn.stadna.project.services.MatchProbabilityClient;

import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final MatchRepository matchRepository;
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
        UserProfile profile = userProfileRepository.findById(userId).orElse(null);
        List<Match> allMatches = matchRepository.findAll();

        if (profile == null) {
            return allMatches;
        }

        return allMatches.stream()
                .filter(m -> m.getStatus() == Match.MatchStatus.SCHEDULED)
                .peek(m -> {
                    double score = calculateAiScore(profile, m);
                    m.setAiScore(score);
                    m.setRecommendedByAi(score >= 0.75); // Threshold for being called "Recommended"
                    
                    System.out.printf("[AI INFERENCE] Match ID: %d | Predict Probability: %.2f | Recommended: %b%n", 
                        m.getId(), score, m.isRecommendedByAi());
                        
                    // Explicitly inject Geometry for the Interactive Angular Maps!
                    MatchLocation geom = locationRepository.findByMatchId(m.getId()).orElse(null);
                    if (geom != null && geom.getLatitude() != null && geom.getLongitude() != null) {
                        m.setLatitude(geom.getLatitude().doubleValue());
                        m.setLongitude(geom.getLongitude().doubleValue());
                    }

                    // Add the weather and traffic probabilities for the casual screen
                    MatchProbabilityClient.MLProbabilityResponse response = probabilityClient.getProbability(m);
                    m.setOccurrenceProbability(response.getProbability());
                    m.setSafetyWarning(response.getVerdict());
                })
                .sorted(Comparator.comparingDouble(Match::getAiScore).reversed())
                .collect(Collectors.toList());
    }

    private double calculateAiScore(UserProfile user, Match match) {
        if (session == null || user.getLatitude() == null || user.getLongitude() == null) {
            return 0.5;
        }

        try {
            MatchLocation location = locationRepository.findByMatchId(match.getId()).orElse(null);
            if (location == null) return 0.5;

            // 1. Raw Feature Extraction (Zero-Math)
            // Vector: [u_lat, u_lon, m_lat, m_lon, u_skill, m_skill, similar, max]
            float userLat = user.getLatitude().floatValue();
            float userLon = user.getLongitude().floatValue();
            float matchLat = location.getLatitude().floatValue();
            float matchLon = location.getLongitude().floatValue();
            
            float userSkill = (float) getSkillId(user.getSkillLevel());
            float matchSkill = (float) getSkillId(match.getSkillLevel());
            
            float similarCount = (float) matchParticipantRepository.countByMatchIdAndUserSkillLevel(match.getId(), user.getSkillLevel());
            float maxPlayers = (float) (match.getMaxPlayersPerTeam() != null ? match.getMaxPlayersPerTeam() : 12);

            float[][] inputData = {{ 
                userLat, userLon, matchLat, matchLon, 
                userSkill, matchSkill, similarCount, maxPlayers 
            }};

            // 2. Prepare ONNX Input
            OnnxTensor tensor = OnnxTensor.createTensor(env, inputData);
            Map<String, OnnxTensor> inputs = Map.of("float_input", tensor);
            
            // 3. Inference
            try (OrtSession.Result results = session.run(inputs)) {
                List<OnnxMap> resultsList = (List<OnnxMap>) results.get(1).getValue();
                OnnxMap probabilitiesMap = resultsList.get(0);
                Map<Long, Float> probabilities = (Map<Long, Float>) probabilitiesMap.getValue();
                return probabilities.get(1L).doubleValue();
            }
        } catch (Exception e) {
            System.err.println("[AI ERROR] Inference failed: " + e.getMessage());
            return 0.5;
        }
    }

    private int getSkillId(Match.SkillLevel skill) {
        if (skill == null) return 0;
        return switch (skill) {
            case ANY -> 0;
            case BEGINNER -> 1;
            case INTERMEDIATE -> 2;
            case ADVANCED -> 3;
        };
    }
}
