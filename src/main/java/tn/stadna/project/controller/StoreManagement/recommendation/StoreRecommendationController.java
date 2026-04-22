package tn.stadna.project.controller.StoreManagement.recommendation;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.User;
import tn.stadna.project.repository.UserRepository;
import tn.stadna.project.services.storeServices.recommendation.StoreRecommendationService;
import tn.stadna.project.services.storeServices.recommendation.dto.StoreRecommendationItemDto;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/recommendations")
@CrossOrigin(origins = "http://localhost:4200")
public class StoreRecommendationController {
    private final StoreRecommendationService recommendationService;
    private final UserRepository userRepository;

    public record RecommendationQuery(List<Long> viewed, Integer limit, String search) {
    }

    @PostMapping("/{userId}")
    public List<StoreRecommendationItemDto> getRecommendations(
            @PathVariable Long userId,
            @RequestBody(required = false) RecommendationQuery query,
            Authentication auth
    ) {
        enforceOwnerOrAdmin(userId, auth);
        List<Long> viewed = query == null || query.viewed() == null ? List.of() : query.viewed();
        int limit = query == null || query.limit() == null ? 8 : query.limit();
        String search = query == null || query.search() == null ? "" : query.search().trim();
        return recommendationService.recommendForUser(userId, viewed, limit, search);
    }

    @PostMapping("/train")
    public Map<String, Object> triggerTraining(Authentication auth) {
        enforceAdmin(auth);
        return recommendationService.triggerTraining();
    }

    private void enforceOwnerOrAdmin(Long userId, Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (admin) {
            return;
        }
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        if (!userId.equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
        }
    }

    private void enforceAdmin(Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (!admin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin role required");
        }
    }
}
