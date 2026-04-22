package tn.stadna.project.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.stadna.project.entities.MatchNotification;
import tn.stadna.project.services.MatchNotificationService;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class MatchNotificationController {
    
    private final MatchNotificationService matchNotificationService;
    
    @GetMapping("/user-match/{userId}")
    public ResponseEntity<List<MatchNotification>> getUserMatchNotifications(@PathVariable Long userId) {
        return ResponseEntity.ok(matchNotificationService.getUserMatchNotifications(userId));
    }
    
    @GetMapping("/user-match/{userId}/unread-count")
    public ResponseEntity<Long> getUnreadCount(@PathVariable Long userId) {
        return ResponseEntity.ok(matchNotificationService.getUnreadCount(userId));
    }
    
    @PostMapping("/{id}/read")
    public ResponseEntity<Void> markAsRead(@PathVariable Long id) {
        matchNotificationService.markAsRead(id);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/user-match/{userId}/read-all")
    public ResponseEntity<Void> markAllAsRead(@PathVariable Long userId) {
        matchNotificationService.markAllAsRead(userId);
        return ResponseEntity.ok().build();
    }

    // Temporary test endpoint for Postman
    @PostMapping("/test")
    public ResponseEntity<MatchNotification> createTestNotification(
            @RequestParam Long userId,
            @RequestParam String content) {
        // Use SYSTEM type for testing
        return ResponseEntity.ok(matchNotificationService.createMatchNotification(
            userId, 
            content, 
            tn.stadna.project.entities.MatchNotificationType.SYSTEM, 
            null
        ));
    }
}
