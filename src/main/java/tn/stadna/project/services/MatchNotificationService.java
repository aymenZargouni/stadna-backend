package tn.stadna.project.services;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.MatchNotification;
import tn.stadna.project.entities.MatchNotificationType;
import tn.stadna.project.entities.User;
import tn.stadna.project.handler.ChatWebSocketHandler;
import tn.stadna.project.repository.MatchNotificationRepository;
import tn.stadna.project.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchNotificationService {
    
    private final MatchNotificationRepository matchNotificationRepository;
    private final UserRepository userRepository;
    
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private ChatWebSocketHandler chatWebSocketHandler;
    
    @Transactional
    public MatchNotification createMatchNotification(Long recipientId, String content, MatchNotificationType type, Long relatedId) {
        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new RuntimeException("Recipient not found"));
        
        MatchNotification notification = new MatchNotification();
        notification.setRecipient(recipient);
        notification.setContent(content);
        notification.setType(type);
        notification.setRelatedId(relatedId);
        notification.setIsRead(false);
        
        MatchNotification saved = matchNotificationRepository.save(notification);
        
        // Push real-time notification
        try {
            chatWebSocketHandler.sendMatchNotification(recipientId, saved);
        } catch (Exception e) {
            // Log but don't fail transaction
        }
        
        return saved;
    }
    
    public List<MatchNotification> getUserMatchNotifications(Long userId) {
        return matchNotificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId);
    }
    
    public Long getUnreadCount(Long userId) {
        return matchNotificationRepository.countByRecipientIdAndIsReadFalse(userId);
    }
    
    @Transactional
    public void markAsRead(Long notificationId) {
        matchNotificationRepository.findById(notificationId).ifPresent(n -> {
            n.setIsRead(true);
            matchNotificationRepository.save(n);
        });
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<MatchNotification> unread = matchNotificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId);
        unread.stream()
                .filter(n -> !n.getIsRead())
                .forEach(n -> n.setIsRead(true));
        matchNotificationRepository.saveAll(unread);
    }
}
