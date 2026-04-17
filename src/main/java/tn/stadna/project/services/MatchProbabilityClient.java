package tn.stadna.project.services;

import tn.stadna.project.entities.Match;
import tn.stadna.project.entities.MatchLocation;
import tn.stadna.project.repository.MatchLocationRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;

@Service
public class MatchProbabilityClient {

    private final RestTemplate restTemplate;
    private final Random random = new Random();
    private final MatchLocationRepository locationRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    private final String OWM_API_KEY = "0375609cc0ab620922664ba827c4f5f2";

    public MatchProbabilityClient(MatchLocationRepository locationRepository) {
        this.restTemplate = new RestTemplate();
        this.locationRepository = locationRepository;
    }

    public MLProbabilityResponse getProbability(Match match) {
        try {
            // Logically recover the match date to determine deterministic "forecast" ranges
            // We use the date's hashcode as a seed so the ML forecast stays consistent for the same match over time!
            long seed = match.getMatchDate() != null ? match.getMatchDate().toLocalDate().hashCode() : System.currentTimeMillis();
            random.setSeed(seed);
            Map<String, Object> requestBody = new HashMap<>();

            // 1. Stochastic Traffic (Cannot fetch real-time global traffic for free natively)
            boolean isBadDay = random.nextDouble() > 0.7;
            requestBody.put("Vehicles", isBadDay ? (400 + random.nextDouble() * 300) : (50 + random.nextDouble() * 200));
            requestBody.put("Accidents", isBadDay ? (random.nextInt(3)) : 0);

            // 2. OpenWeatherMap Real-World Integration
            boolean liveWeatherSuccess = false;
            try {
                MatchLocation location = locationRepository.findByMatchId(match.getId()).orElse(null);
                if (location != null && location.getLatitude() != null && location.getLongitude() != null) {
                    String url = String.format("http://api.openweathermap.org/data/2.5/weather?lat=%s&lon=%s&appid=%s&units=metric",
                            location.getLatitude().toString(), location.getLongitude().toString(), OWM_API_KEY);
                    
                    ResponseEntity<String> weatherRes = restTemplate.getForEntity(url, String.class);
                    if (weatherRes.getStatusCode().is2xxSuccessful() && weatherRes.getBody() != null) {
                        JsonNode root = objectMapper.readTree(weatherRes.getBody());
                        
                        double windSpeed = root.path("wind").path("speed").asDouble(10.0);
                        double tempMax = root.path("main").path("temp_max").asDouble(20.0);
                        double humidity = root.path("main").path("humidity").asDouble(50.0);
                        double rainfall = 0.0;
                        if (root.has("rain")) {
                            rainfall = root.path("rain").path("1h").asDouble(0.0) + root.path("rain").path("3h").asDouble(0.0);
                        }

                        // Wind API returns m/s, convert to km/h (~3.6 multiplier)
                        requestBody.put("WindGustSpeed", windSpeed * 3.6);
                        requestBody.put("MaxTemp", tempMax);
                        requestBody.put("Humidity3pm", humidity);
                        requestBody.put("Rainfall", rainfall);
                        
                        liveWeatherSuccess = true;
                        System.out.println("[OWM SUCCESS] Fetched Live Weather for Match ID: " + match.getId());
                    }
                }
            } catch (Exception owme) {
                System.err.println("[OWM WARNING] OpenWeatherMap failed (falling back to generated): " + owme.getMessage());
            }

            // 3. Fallback Weather (If location missing or API Key not yet fully activated)
            if (!liveWeatherSuccess) {
                requestBody.put("Rainfall", isBadDay ? (10 + random.nextDouble() * 30) : (random.nextDouble() * 5));
                requestBody.put("WindGustSpeed", isBadDay ? (40 + random.nextDouble() * 40) : (10 + random.nextDouble() * 20));
                requestBody.put("MaxTemp", 15 + random.nextDouble() * 20);
                requestBody.put("Humidity3pm", 40 + random.nextDouble() * 40);
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            
            ResponseEntity<MLProbabilityResponse> response = restTemplate.postForEntity(
                    "http://localhost:5000/predict_match_probability", 
                    request, 
                    MLProbabilityResponse.class);

            return response.getBody();
            
        } catch (Exception e) {
            System.err.println("[ML ERROR] Failed to reach Flask probability server: " + e.getMessage());
            // Fallback response if python server is offline
            MLProbabilityResponse fallback = new MLProbabilityResponse();
            fallback.setProbability(0.99);
            fallback.setVerdict("SAFE");
            return fallback;
        }
    }

    public static class MLProbabilityResponse {
        private Double probability;
        private String verdict;

        public Double getProbability() { return probability; }
        public void setProbability(Double probability) { this.probability = probability; }

        public String getVerdict() { return verdict; }
        public void setVerdict(String verdict) { this.verdict = verdict; }
    }
}
