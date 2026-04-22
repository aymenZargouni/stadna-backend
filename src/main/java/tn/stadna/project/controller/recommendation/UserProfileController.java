package tn.stadna.project.controller.recommendation;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.SkillLevel;
import tn.stadna.project.entities.Position;
import tn.stadna.project.entities.UserProfile;
import tn.stadna.project.repository.UserProfileRepository;
import tn.stadna.project.repository.UserRepository;

import java.util.Map;

@RestController
@RequestMapping("/api/user-profiles")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileRepository profileRepository;
    private final UserRepository userRepository;

    @PostMapping("/save")
    public ResponseEntity<UserProfile> saveProfile(@RequestBody Map<String, Object> payload) {
        Long userId = Long.valueOf(payload.get("userId").toString());
        
        // Find user, or throw error
        return userRepository.findById(userId).map(user -> {
            UserProfile profile = profileRepository.findById(userId).orElse(null);
            
            if (profile == null) {
                profile = new UserProfile();
                profile.setNewProfile(true);
                profile.setUser(user);
                profile.setUserId(userId);
            }
            
            if (payload.containsKey("skillLevel")) {
                profile.setSkillLevel(SkillLevel.valueOf(payload.get("skillLevel").toString()));
            }
            if (payload.containsKey("preferredPosition")) {
                profile.setPreferredPosition(Position.valueOf(payload.get("preferredPosition").toString()));
            }
            if (payload.containsKey("maxDistanceKm")) {
                profile.setMaxDistanceKm(Integer.valueOf(payload.get("maxDistanceKm").toString()));
            }
            
            // For now, we set default coords if missing, or use payload if you added them
            if (payload.containsKey("latitude")) profile.setLatitude(new java.math.BigDecimal(payload.get("latitude").toString()));
            if (payload.containsKey("longitude")) profile.setLongitude(new java.math.BigDecimal(payload.get("longitude").toString()));

            return ResponseEntity.ok(profileRepository.save(profile));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserProfile> getProfile(@PathVariable Long userId) {
        return profileRepository.findById(userId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
