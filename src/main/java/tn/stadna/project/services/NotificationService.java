package tn.stadna.project.services;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.stadna.project.entities.Notification;
import tn.stadna.project.entities.NotificationType;
import tn.stadna.project.entities.User;
import tn.stadna.project.handler.ChatWebSocketHandler;
import tn.stadna.project.repository.NotificationRepository;
import tn.stadna.project.repository.UserRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private ChatWebSocketHandler chatWebSocketHandler;
    
    @Transactional
    public Notification createNotification(Long recipientId, String content, NotificationType type, Long relatedId) {
        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new RuntimeException("Recipient not found"));
        
        Notification notification = new Notification();
        notification.setRecipient(recipient);
        notification.setContent(content);
        notification.setType(type);
        notification.setRelatedId(relatedId);
        notification.setIsRead(false);
        
        Notification saved = notificationRepository.save(notification);
        
        // Push real-time notification
        try {
            chatWebSocketHandler.sendNotification(recipientId, saved);
        } catch (Exception e) {
            // Log but don't fail transaction
        }
        
        return saved;
    }
    
    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId);
    }
    
    public Long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientIdAndIsReadFalse(userId);
    }
    
    @Transactional
    public void markAsRead(Long notificationId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            n.setIsRead(true);
            notificationRepository.save(n);
        });
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        List<Notification> unread = notificationRepository.findByRecipientIdOrderByCreatedAtDesc(userId);
        unread.stream()
                .filter(n -> !n.getIsRead())
                .forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(unread);
    }
}
