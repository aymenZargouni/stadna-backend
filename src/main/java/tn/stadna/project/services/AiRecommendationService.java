package tn.stadna.project.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tn.stadna.project.entities.Booking;
import tn.stadna.project.entities.Stadium;
import tn.stadna.project.repository.BookingRepository;
import tn.stadna.project.repository.StadiumRepository;

import java.util.*;

@Service
public class AiRecommendationService {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private StadiumRepository stadiumRepository;

    private final RestTemplate restTemplate = new RestTemplate();
    private final String FLASK_API_URL = "http://127.0.0.1:5000/predict_recommendations";

    public Map<String, Object> getRecommendationsForUser(Long userId) {
        // 1. Fetch user's historical bookings to build profile
        List<Booking> userBookings = bookingRepository.findByUserId(userId);
        
        int preferredSurface = 0; // Default Grass
        int preferredHour = 18;   // Default 18:00
        
        if (userBookings != null && !userBookings.isEmpty()) {
            int grassCount = 0;
            int turfCount = 0;
            long totalHour = 0;
            
            for (Booking b : userBookings) {
                totalHour += b.getStartTime().getHour();
                Optional<Stadium> s = stadiumRepository.findById(b.getStadiumId());
                if (s.isPresent()) {
                    String surface = s.get().getSurfaceType().toLowerCase();
                    if (surface.contains("turf") || surface.contains("synth")) {
                        turfCount++;
                    } else {
                        grassCount++;
                    }
                }
            }
            
            preferredSurface = (turfCount > grassCount) ? 1 : 0;
            preferredHour = (int) (totalHour / userBookings.size());
        }

        // 2. Fetch Live Weather Data
        // Mocking weather as 0 (Clear) for now. 
        // TODO: Replace with real OpenWeatherMap API call
        int currentWeather = 0; 

        // 3. Serialize available stadiums/slots for AI evaluation
        List<Stadium> allStadiums = stadiumRepository.findAll();
        List<Map<String, Object>> availableSlots = new ArrayList<>();
        
        for (Stadium s : allStadiums) {
            Map<String, Object> slot = new HashMap<>();
            slot.put("stadium_id", s.getId());
            
            int surface = (s.getSurfaceType() != null && 
                          (s.getSurfaceType().toLowerCase().contains("turf") || 
                           s.getSurfaceType().toLowerCase().contains("synth"))) ? 1 : 0;
                           
            slot.put("stadium_surface", surface);
            slot.put("stadium_price", s.getPricePerHour());
            slot.put("actual_time", preferredHour);
            
            availableSlots.add(slot);
        }

        // 4. Construct JSON Payload for Flask
        Map<String, Object> payload = new HashMap<>();
        payload.put("user_pref_surface", preferredSurface);
        payload.put("user_pref_time", preferredHour);
        payload.put("weather", currentWeather);
        payload.put("available_slots", availableSlots);

        // 5. Query the Python Microservice!
        ResponseEntity<Map> response = restTemplate.postForEntity(FLASK_API_URL, payload, Map.class);
        
        return response.getBody();
    }
}
