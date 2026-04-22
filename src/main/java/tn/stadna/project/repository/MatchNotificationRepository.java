package tn.stadna.project.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import tn.stadna.project.entities.MatchNotification;
import tn.stadna.project.entities.User;

import java.util.List;

@Repository
public interface MatchNotificationRepository extends JpaRepository<MatchNotification, Long> {
    List<MatchNotification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);
    Long countByRecipientIdAndIsReadFalse(Long recipientId);
}
